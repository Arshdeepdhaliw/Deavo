-- Madadgar Phase 1: Row-Level Security (RLS) Policies & Privacy RPCs
-- Strictly enforces RLS on every table, phone privacy until hire, verified-only offers,
-- completed-only reviews, and DPDP Act account erasure.

-- ============================================================================
-- 1. ENABLE RLS ON EVERY TABLE
-- ============================================================================
alter table public.profiles enable row level security;
alter table public.workers enable row level security;
alter table public.categories enable row level security;
alter table public.jobs enable row level security;
alter table public.offers enable row level security;
alter table public.payments enable row level security;
alter table public.escrow_ledger enable row level security;
alter table public.reviews enable row level security;
alter table public.messages enable row level security;
alter table public.disputes enable row level security;
alter table public.notifications enable row level security;
alter table public.payouts enable row level security;
alter table public.platform_settings enable row level security;

-- ============================================================================
-- 2. SECURITY DEFINER HELPER FUNCTIONS
-- ============================================================================
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid()
      and role = 'admin'
      and is_banned = false
      and deleted_at is null
  );
$$;

create or replace function public.is_not_banned()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid()
      and is_banned = false
      and deleted_at is null
  );
$$;

create or replace function public.is_verified_worker()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.workers w
    join public.profiles p on p.id = w.id
    where w.id = auth.uid()
      and w.verification_status = 'approved'
      and p.is_banned = false
      and p.deleted_at is null
  );
$$;

create or replace function public.is_job_participant(target_job_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.jobs j
    where j.id = target_job_id
      and (j.customer_id = auth.uid() or j.hired_worker_id = auth.uid())
  );
$$;

-- ============================================================================
-- 3. PROFILES (Phone hidden from other users; only owner or admin reads full row)
-- ============================================================================
create policy "profiles_select_own_or_admin"
  on public.profiles for select
  using (auth.uid() = id or public.is_admin());

create policy "profiles_insert_own"
  on public.profiles for insert
  with check (auth.uid() = id and role in ('customer', 'worker'));

create policy "profiles_update_own_safe"
  on public.profiles for update
  using (auth.uid() = id)
  with check (
    auth.uid() = id
    and role in ('customer', 'worker')
    and is_banned = (select p.is_banned from public.profiles p where p.id = auth.uid())
  );

create policy "profiles_admin_update_all"
  on public.profiles for update
  using (public.is_admin());

-- Safe public worker summary view (excludes phone number and sensitive KYC data)
create or replace view public.public_worker_cards as
select
  w.id,
  p.full_name,
  p.city,
  p.avatar_url,
  w.skills,
  w.service_area_label,
  w.service_radius_km,
  w.verification_status,
  w.avg_rating,
  w.total_reviews,
  w.completed_jobs_count
from public.workers w
join public.profiles p on p.id = w.id
where p.is_banned = false and p.deleted_at is null;

-- Phone reveal RPC: ONLY returns counterparty phone AFTER job is hired
create or replace function public.get_hired_counterparty_phone(target_job_id uuid)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
  v_job public.jobs%rowtype;
  v_target_user_id uuid;
  v_phone text;
begin
  select * into v_job from public.jobs where id = target_job_id;
  if not found then
    return null;
  end if;

  if v_job.status not in ('hired', 'worker_done', 'completed', 'disputed') then
    return null;
  end if;

  if auth.uid() = v_job.customer_id then
    v_target_user_id := v_job.hired_worker_id;
  elsif auth.uid() = v_job.hired_worker_id then
    v_target_user_id := v_job.customer_id;
  else
    return null;
  end if;

  select phone into v_phone from public.profiles where id = v_target_user_id;
  return v_phone;
end;
$$;

-- DPDP Act Data Deletion RPC
create or replace function public.delete_my_account_data()
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
begin
  if v_uid is null then
    raise exception 'Not authenticated';
  end if;

  if exists (
    select 1 from public.jobs
    where (customer_id = v_uid or hired_worker_id = v_uid)
      and status in ('hired', 'worker_done', 'disputed')
  ) then
    raise exception 'Cannot delete account while an active escrow job or dispute is open';
  end if;

  -- Anonymize personal identifiers while preserving immutable GST/escrow financial audit integrity
  update public.profiles
  set
    phone = null,
    full_name = 'Deleted User',
    city = '',
    avatar_url = null,
    fcm_token = null,
    deleted_at = now()
  where id = v_uid;

  update public.workers
  set
    govt_id_doc_path = 'REDACTED',
    selfie_path = 'REDACTED',
    upi_id = null,
    bank_account_masked = null,
    verification_status = 'rejected',
    rejection_reason = 'DPDP account deletion requested'
  where id = v_uid;

  delete from public.notifications where user_id = v_uid;
end;
$$;

-- ============================================================================
-- 4. WORKERS
-- ============================================================================
create policy "workers_select_own_or_approved_or_admin"
  on public.workers for select
  using (
    auth.uid() = id
    or verification_status = 'approved'
    or public.is_admin()
  );

create policy "workers_insert_own"
  on public.workers for insert
  with check (
    auth.uid() = id
    and public.is_not_banned()
    and verification_status = 'pending'
  );

create policy "workers_update_own_non_privileged"
  on public.workers for update
  using (auth.uid() = id and public.is_not_banned())
  with check (
    auth.uid() = id
    and verification_status = (select w.verification_status from public.workers w where w.id = auth.uid())
    and wallet_balance_paise = (select w.wallet_balance_paise from public.workers w where w.id = auth.uid())
  );

create policy "workers_admin_manage"
  on public.workers for update
  using (public.is_admin());

-- ============================================================================
-- 5. CATEGORIES
-- ============================================================================
create policy "categories_select_active_or_admin"
  on public.categories for select
  using (is_active = true or public.is_admin());

create policy "categories_admin_write"
  on public.categories for all
  using (public.is_admin())
  with check (public.is_admin());

-- ============================================================================
-- 6. JOBS
-- ============================================================================
create policy "jobs_select_customer_worker_or_open_verified"
  on public.jobs for select
  using (
    customer_id = auth.uid()
    or hired_worker_id = auth.uid()
    or public.is_admin()
    or (status = 'open' and public.is_verified_worker())
  );

create policy "jobs_insert_customer"
  on public.jobs for insert
  with check (
    customer_id = auth.uid()
    and public.is_not_banned()
    and status = 'open'
    and hired_worker_id is null
  );

create policy "jobs_update_participant_or_admin"
  on public.jobs for update
  using (
    customer_id = auth.uid()
    or hired_worker_id = auth.uid()
    or public.is_admin()
  );

-- ============================================================================
-- 7. OFFERS (Only ID-verified workers can send offers on open jobs)
-- ============================================================================
create policy "offers_select_worker_or_job_owner_or_admin"
  on public.offers for select
  using (
    worker_id = auth.uid()
    or exists (select 1 from public.jobs j where j.id = job_id and j.customer_id = auth.uid())
    or public.is_admin()
  );

create policy "offers_insert_verified_worker_only"
  on public.offers for insert
  with check (
    worker_id = auth.uid()
    and public.is_verified_worker()
    and status = 'pending'
    and exists (
      select 1 from public.jobs j
      where j.id = job_id
        and j.status = 'open'
        and j.customer_id <> auth.uid()
    )
  );

create policy "offers_update_worker_withdraw_or_customer_decide"
  on public.offers for update
  using (
    worker_id = auth.uid()
    or exists (select 1 from public.jobs j where j.id = job_id and j.customer_id = auth.uid())
    or public.is_admin()
  );

-- ============================================================================
-- 8. PAYMENTS & ESCROW LEDGER (Writes strictly via Edge Functions / service_role)
-- ============================================================================
create policy "payments_select_participant_or_admin"
  on public.payments for select
  using (
    customer_id = auth.uid()
    or worker_id = auth.uid()
    or public.is_admin()
  );

create policy "escrow_ledger_select_participant_or_admin"
  on public.escrow_ledger for select
  using (
    public.is_job_participant(job_id)
    or public.is_admin()
  );

-- ============================================================================
-- 9. REVIEWS (Only customer of a completed job can insert)
-- ============================================================================
create policy "reviews_select_public"
  on public.reviews for select
  using (true);

create policy "reviews_insert_completed_job_only"
  on public.reviews for insert
  with check (
    reviewer_id = auth.uid()
    and exists (
      select 1 from public.jobs j
      where j.id = job_id
        and j.customer_id = auth.uid()
        and j.hired_worker_id = reviews.worker_id
        and j.status = 'completed'
    )
  );

-- ============================================================================
-- 10. MESSAGES (Chat between customer & worker who offered or is hired)
-- ============================================================================
create policy "messages_select_participants_or_admin"
  on public.messages for select
  using (
    public.is_job_participant(job_id)
    or exists (
      select 1 from public.offers o
      where o.job_id = messages.job_id and o.worker_id = auth.uid()
    )
    or public.is_admin()
  );

create policy "messages_insert_participants"
  on public.messages for insert
  with check (
    sender_id = auth.uid()
    and public.is_not_banned()
    and (
      public.is_job_participant(job_id)
      or exists (
        select 1 from public.offers o
        where o.job_id = messages.job_id and o.worker_id = auth.uid()
      )
    )
  );

-- ============================================================================
-- 11. DISPUTES
-- ============================================================================
create policy "disputes_select_participant_or_admin"
  on public.disputes for select
  using (
    public.is_job_participant(job_id)
    or public.is_admin()
  );

create policy "disputes_insert_participant"
  on public.disputes for insert
  with check (
    raised_by = auth.uid()
    and public.is_job_participant(job_id)
  );

create policy "disputes_admin_update"
  on public.disputes for update
  using (public.is_admin());

-- ============================================================================
-- 12. NOTIFICATIONS
-- ============================================================================
create policy "notifications_select_own"
  on public.notifications for select
  using (user_id = auth.uid() or public.is_admin());

create policy "notifications_update_own_read"
  on public.notifications for update
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- ============================================================================
-- 13. PAYOUTS
-- ============================================================================
create policy "payouts_select_own_or_admin"
  on public.payouts for select
  using (worker_id = auth.uid() or public.is_admin());

create policy "payouts_insert_verified_worker"
  on public.payouts for insert
  with check (
    worker_id = auth.uid()
    and public.is_verified_worker()
    and status = 'requested'
  );

-- ============================================================================
-- 14. PLATFORM SETTINGS
-- ============================================================================
create policy "platform_settings_select_authenticated"
  on public.platform_settings for select
  using (auth.uid() is not null);

create policy "platform_settings_admin_update"
  on public.platform_settings for update
  using (public.is_admin());
