// Supabase Edge Function: release-escrow
// Releases escrow to worker wallet / Razorpay Route on customer confirmation or 48h auto-release.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

Deno.serve(async (req) => {
  const supabase = createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!
  );

  const { job_id, mode = "customer_confirm" } = await req.json();

  const { data: job } = await supabase.from("jobs").select("*").eq("id", job_id).single();
  if (!job || job.status !== "worker_done") {
    return new Response(JSON.stringify({ error: "Job must be in worker_done state" }), { status: 400 });
  }

  const { data: payment } = await supabase.from("payments").select("*").eq("job_id", job_id).single();
  if (!payment) {
    return new Response(JSON.stringify({ error: "Payment record missing" }), { status: 404 });
  }

  const nextPaymentStatus = payment.payment_mode === "cash_on_job" ? "cash_settled" : "released";
  const nowIso = new Date().toISOString();

  await supabase.from("payments").update({
    status: nextPaymentStatus,
    released_at: nowIso,
  }).eq("id", payment.id);

  await supabase.from("jobs").update({
    status: "completed",
    completed_at: nowIso,
  }).eq("id", job_id);

  const entryType = mode === "auto_release" ? "auto_release" : "release";
  await supabase.from("escrow_ledger").insert([
    { payment_id: payment.id, job_id, entry_type: entryType, amount_paise: payment.worker_net_paise },
    { payment_id: payment.id, job_id, entry_type: "commission_deduct", amount_paise: payment.commission_paise },
    { payment_id: payment.id, job_id, entry_type: "gst_deduct", amount_paise: payment.gst_on_commission_paise },
  ]);

  if (payment.payment_mode === "razorpay_escrow") {
    const { data: worker } = await supabase
      .from("workers")
      .select("wallet_balance_paise, completed_jobs_count")
      .eq("id", job.hired_worker_id)
      .single();

    if (worker) {
      await supabase.from("workers").update({
        wallet_balance_paise: Number(worker.wallet_balance_paise) + Number(payment.worker_net_paise),
        completed_jobs_count: Number(worker.completed_jobs_count) + 1,
      }).eq("id", job.hired_worker_id);
    }
  }

  return new Response(JSON.stringify({ status: "completed", released_paise: payment.worker_net_paise }), {
    status: 200,
    headers: { "Content-Type": "application/json" },
  });
});
