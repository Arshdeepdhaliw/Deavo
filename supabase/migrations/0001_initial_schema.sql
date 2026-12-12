-- Madadgar Phase 1: Initial PostgreSQL Schema
-- Covers all 12 core domain tables + platform_settings, enums, constraints, indexes, and triggers.

create extension if not exists "pgcrypto";

-- ============================================================================
-- 1. ENUMS
-- ============================================================================
create type public.user_role as enum ('customer', 'worker', 'admin');
create type public.language_code as enum ('en', 'hi');
create type public.govt_id_type as enum ('aadhaar', 'pan', 'driving_licence');
create type public.verification_status as enum ('pending', 'approved', 'rejected');
create type public.job_status as enum ('open', 'hired', 'worker_done', 'completed', 'disputed', 'cancelled');
create type public.offer_status as enum ('pending', 'accepted', 'rejected', 'withdrawn');
create type public.payment_mode as enum ('razorpay_escrow', 'cash_on_job');
create type public.payment_status as enum (
  'created',
  'authorized',
  'held_in_escrow',
  'released',
  'refunded',
  'cash_pending',
  'cash_settled'
);
create type public.ledger_entry_type as enum (
  'hold',
  'release',
  'auto_release',
  'commission_deduct',
  'gst_deduct',
  'refund'
);
create type public.dispute_status as enum ('open', 'under_review', 'resolved_refund', 'resolved_release');
create type public.payout_status as enum ('requested', 'processing', 'processed', 'failed');

-- ============================================================================
-- 2. UTILITY TRIGGER FUNCTION FOR updated_at
-- ============================================================================
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- ============================================================================
-- 3. CORE TABLES
-- ============================================================================

-- 3.1 profiles (1:1 with auth.users)
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  phone text unique,
  full_name text not null default '',
  role public.user_role not null default 'customer',
  preferred_language public.language_code not null default 'en',
  city text not null default '',
  avatar_url text,
  fcm_token text,
  is_banned boolean not null default false,
  dpdp_consent_accepted_at timestamptz,
  dpdp_consent_version text not null default '1.0',
  deleted_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

-- 3.2 workers (verification & service radius metadata)
create table public.workers (
  id uuid primary key references public.profiles(id) on delete cascade,
  govt_id_type public.govt_id_type not null,
  govt_id_last4 text not null check (char_length(govt_id_last4) = 4),
  govt_id_doc_path text not null,
  selfie_path text not null,
  verification_status public.verification_status not null default 'pending',
  rejection_reason text,
  verified_by uuid references public.profiles(id),
  verified_at timestamptz,
  skills text[] not null default '{}',
  service_area_label text not null default '',
  service_area_lat double precision,
  service_area_lng double precision,
  service_radius_km integer not null default 10 check (service_radius_km between 1 and 50),
  upi_id text,
  bank_account_masked text,
  razorpay_linked_account_id text,
  avg_rating numeric(3, 2) not null default 0.00,
  total_reviews integer not null default 0,
  completed_jobs_count integer not null default 0,
  wallet_balance_paise bigint not null default 0 check (wallet_balance_paise >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index idx_workers_verification_status on public.workers(verification_status);
create index idx_workers_skills on public.workers using gin(skills);

create trigger trg_workers_updated_at
  before update on public.workers
  for each row execute function public.set_updated_at();

-- 3.3 categories
create table public.categories (
  id uuid primary key default gen_random_uuid(),
  slug text not null unique,
  name_en text not null,
  name_hi text not null,
  description_en text not null default '',
  description_hi text not null default '',
  icon_key text not null,
  is_active boolean not null default true,
  sort_order integer not null default 0,
  created_at timestamptz not null default now()
);

-- 3.4 jobs
create table public.jobs (
  id uuid primary key default gen_random_uuid(),
  customer_id uuid not null references public.profiles(id) on delete cascade,
  category_id uuid not null references public.categories(id),
  title text not null check (char_length(title) between 3 and 120),
  description text not null check (char_length(description) between 10 and 2000),
  photo_urls text[] not null default '{}' check (coalesce(array_length(photo_urls, 1), 0) <= 3),
  address_text text not null,
  lat double precision not null,
  lng double precision not null,
  preferred_time_slot text not null,
  status public.job_status not null default 'open',
  hired_worker_id uuid references public.workers(id),
  agreed_amount_paise bigint check (agreed_amount_paise is null or agreed_amount_paise > 0),
  payment_mode public.payment_mode,
  worker_done_at timestamptz,
  auto_release_at timestamptz,
  completed_at timestamptz,
  cancelled_at timestamptz,
  cancellation_reason text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index idx_jobs_customer_id on public.jobs(customer_id);
create index idx_jobs_status on public.jobs(status);
create index idx_jobs_category_id on public.jobs(category_id);
create index idx_jobs_hired_worker on public.jobs(hired_worker_id);

create trigger trg_jobs_updated_at
  before update on public.jobs
  for each row execute function public.set_updated_at();

-- 3.5 offers
create table public.offers (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null references public.jobs(id) on delete cascade,
  worker_id uuid not null references public.workers(id) on delete cascade,
  amount_paise bigint not null check (amount_paise > 0),
  estimated_duration_mins integer not null check (estimated_duration_mins between 15 and 1440),
  note text not null default '' check (char_length(note) <= 500),
  status public.offer_status not null default 'pending',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (job_id, worker_id)
);

create index idx_offers_job_id on public.offers(job_id);
create index idx_offers_worker_id on public.offers(worker_id);

create trigger trg_offers_updated_at
  before update on public.offers
  for each row execute function public.set_updated_at();

-- 3.6 payments
create table public.payments (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null unique references public.jobs(id) on delete restrict,
  customer_id uuid not null references public.profiles(id),
  worker_id uuid not null references public.workers(id),
  payment_mode public.payment_mode not null,
  razorpay_order_id text unique,
  razorpay_payment_id text unique,
  gross_amount_paise bigint not null check (gross_amount_paise > 0),
  commission_rate_bps integer not null check (commission_rate_bps between 0 and 5000),
  commission_paise bigint not null check (commission_paise >= 0),
  gst_rate_bps integer not null default 1800,
  gst_on_commission_paise bigint not null check (gst_on_commission_paise >= 0),
  worker_net_paise bigint not null check (worker_net_paise >= 0),
  status public.payment_status not null default 'created',
  released_at timestamptz,
  refunded_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index idx_payments_customer_id on public.payments(customer_id);
create index idx_payments_worker_id on public.payments(worker_id);
create index idx_payments_status on public.payments(status);

create trigger trg_payments_updated_at
  before update on public.payments
  for each row execute function public.set_updated_at();

-- 3.7 escrow_ledger (immutable append-only audit log)
create table public.escrow_ledger (
  id uuid primary key default gen_random_uuid(),
  payment_id uuid not null references public.payments(id) on delete restrict,
  job_id uuid not null references public.jobs(id) on delete restrict,
  entry_type public.ledger_entry_type not null,
  amount_paise bigint not null check (amount_paise >= 0),
  actor_id uuid references public.profiles(id),
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create index idx_escrow_ledger_payment_id on public.escrow_ledger(payment_id);
create index idx_escrow_ledger_job_id on public.escrow_ledger(job_id);

-- 3.8 reviews (only after job completed)
create table public.reviews (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null references public.jobs(id) on delete cascade,
  reviewer_id uuid not null references public.profiles(id) on delete cascade,
  worker_id uuid not null references public.workers(id) on delete cascade,
  rating integer not null check (rating between 1 and 5),
  comment text not null default '' check (char_length(comment) <= 1000),
  created_at timestamptz not null default now(),
  unique (job_id, reviewer_id)
);

create index idx_reviews_worker_id on public.reviews(worker_id);

-- 3.9 messages (in-app chat scoped to a job)
create table public.messages (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null references public.jobs(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  body text not null check (char_length(body) between 1 and 1500),
  contains_redacted_contact boolean not null default false,
  created_at timestamptz not null default now()
);

create index idx_messages_job_created on public.messages(job_id, created_at asc);

-- 3.10 disputes
create table public.disputes (
  id uuid primary key default gen_random_uuid(),
  job_id uuid not null unique references public.jobs(id) on delete cascade,
  raised_by uuid not null references public.profiles(id),
  reason text not null check (char_length(reason) between 10 and 2000),
  evidence_urls text[] not null default '{}',
  status public.dispute_status not null default 'open',
  resolution_note text,
  resolved_by uuid references public.profiles(id),
  resolved_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger trg_disputes_updated_at
  before update on public.disputes
  for each row execute function public.set_updated_at();

-- 3.11 notifications
create table public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  type text not null,
  title_en text not null,
  title_hi text not null,
  body_en text not null,
  body_hi text not null,
  data jsonb not null default '{}'::jsonb,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

create index idx_notifications_user_unread on public.notifications(user_id, is_read, created_at desc);

-- 3.12 payouts
create table public.payouts (
  id uuid primary key default gen_random_uuid(),
  worker_id uuid not null references public.workers(id) on delete restrict,
  amount_paise bigint not null check (amount_paise > 0),
  destination_type text not null check (destination_type in ('bank', 'upi')),
  destination_masked text not null,
  razorpay_payout_id text unique,
  status public.payout_status not null default 'requested',
  failure_reason text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index idx_payouts_worker_id on public.payouts(worker_id);

create trigger trg_payouts_updated_at
  before update on public.payouts
  for each row execute function public.set_updated_at();

-- 3.13 platform_settings (singleton config row managed by Admin)
create table public.platform_settings (
  id integer primary key default 1 check (id = 1),
  default_commission_bps integer not null default 1500 check (default_commission_bps between 0 and 5000),
  gst_on_commission_bps integer not null default 1800 check (gst_on_commission_bps between 0 and 3000),
  auto_release_hours integer not null default 48 check (auto_release_hours between 1 and 168),
  updated_by uuid references public.profiles(id),
  updated_at timestamptz not null default now()
);

insert into public.platform_settings (id, default_commission_bps, gst_on_commission_bps, auto_release_hours)
values (1, 1500, 1800, 48)
on conflict (id) do nothing;

-- ============================================================================
-- 4. AUTH BOOTSTRAP & DOMAIN TRIGGERS
-- ============================================================================

-- Automatically create a profile row when a user signs up via Phone OTP
create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, phone, role)
  values (new.id, new.phone, 'customer')
  on conflict (id) do update
    set phone = coalesce(excluded.phone, public.profiles.phone);
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_auth_user();

-- Keep workers.avg_rating and workers.total_reviews synchronized on review insert
create or replace function public.sync_worker_rating()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.workers
  set
    avg_rating = coalesce((select round(avg(rating)::numeric, 2) from public.reviews where worker_id = new.worker_id), 0.00),
    total_reviews = (select count(*) from public.reviews where worker_id = new.worker_id)
  where id = new.worker_id;
  return new;
end;
$$;

create trigger trg_reviews_sync_worker_rating
  after insert on public.reviews
  for each row execute function public.sync_worker_rating();

-- ============================================================================
-- 5. SEED INITIAL SERVICE CATEGORIES (EN + HI)
-- ============================================================================
insert into public.categories (slug, name_en, name_hi, description_en, description_hi, icon_key, sort_order)
values
  ('ac-repair', 'AC Repair & Service', 'एसी मरम्मत और सर्विस', 'Split & window AC gas refill, cooling fix, jet cleaning', 'स्प्लिट और विंडो एसी गैस रिफिल, कूलिंग और सफाई', 'ac_unit', 1),
  ('fan-repair', 'Fan & Appliance', 'पंखा और उपकरण', 'Ceiling, exhaust, pedestal fan & cooler motor repair', 'सीलिंग, एग्जॉस्ट, पेडेस्टल पंखा और कूलर रिपेयर', 'toys_fan', 2),
  ('electrician', 'Electrician', 'इलेक्ट्रीशियन', 'MCB, switchboard, inverter wiring, short-circuit fix', 'एमसीबी, स्विचबोर्ड, इन्वर्टर वायरिंग और फॉल्ट सुधार', 'electrical_services', 3),
  ('plumber', 'Plumber', 'प्लंबर', 'Tap leak, pipe block, motor, tank & bathroom fittings', 'नल लीकेज, पाइप ब्लॉक, मोटर, टंकी और बाथरूम फिटिंग', 'plumbing', 4),
  ('car-repair', 'Car Mechanic', 'कार मैकेनिक', 'Jumpstart, AC check, brake, battery & doorstep service', 'जंपस्टार्ट, एसी जांच, ब्रेक, बैटरी और डोरस्टेप सर्विस', 'directions_car', 5),
  ('bike-repair', 'Bike & Scooter', 'बाइक और स्कूटर', 'Puncture, clutch, oil change, starting & breakdown help', 'पंक्चर, क्लच, ऑयल चेंज, स्टार्टिंग और ब्रेकडाउन मदद', 'two_wheeler', 6)
on conflict (slug) do nothing;
