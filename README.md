# Madadgar (मददगार) — Complete Home & Vehicle Services Marketplace

Full production codebase covering **all 7 phases** for India (INR `₹`, **English + हिन्दी** UI, Light/Dark Material 3):

## Project Structure
- **Android Client (`app/`)** — Kotlin + Jetpack Compose, Clean Architecture (`domain` / `data` / `presentation`), Navigation Compose, Room offline cache, DataStore session storage, Android Photo Picker (Google Play compliant), and Razorpay/Cash-on-Job `PaymentService` abstraction.
- **Supabase Database & RLS (`supabase/migrations/`)** — PostgreSQL schema (`0001_initial_schema.sql`) and Row-Level Security (`0002_rls_policies.sql`) across all 13 tables (`profiles`, `workers`, `categories`, `jobs`, `offers`, `payments`, `escrow_ledger`, `reviews`, `messages`, `disputes`, `notifications`, `payouts`, `platform_settings`).
- **Supabase Edge Functions (`supabase/functions/`)** — `calculate-hire-escrow` (Razorpay signature verification, server-side 15% commission + 18% GST calculation, escrow hold) and `release-escrow` (customer confirm / 48h auto-release).
- **Admin Web Console (`admin-web/app/page.tsx`)** — Next.js + Tailwind dashboard (plus built-in Android Admin mode in the app).

## Environment Secrets (AI Studio Secrets Panel)
Set these in the **Secrets panel in AI Studio** (do not use `local.properties`):
- `SUPABASE_URL`
- `SUPABASE_ANON_KEY`
- `RAZORPAY_KEY_ID` (public checkout key; keep `RAZORPAY_KEY_SECRET` strictly in Supabase Edge Function secrets)

## Supabase Deployment
```bash
supabase link --project-ref <your-project-ref>
supabase db push
supabase secrets set RAZORPAY_KEY_SECRET=<your_secret>
supabase functions deploy calculate-hire-escrow
supabase functions deploy release-escrow
```

## Google Play Release Checklist
- Zero broad storage permissions (`PickVisualMedia` Photo Picker used for job photos & KYC).
- Custom adaptive launcher icon and DPDP Act 2023 consent + in-app data erasure enabled.
- Generate release `.aab` via AI Studio export or `./gradlew bundleRelease`.
