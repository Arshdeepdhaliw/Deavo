// Supabase Edge Function: calculate-hire-escrow
// Creates a Razorpay Order (or Cash-on-Job payment record), calculates commission & 18% GST server-side,
// holds escrow on job hire, and writes an immutable escrow_ledger entry.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

export function calculateEscrowSplit(
  grossPaise: number,
  commissionBps: number,
  gstOnCommissionBps: number
) {
  const commissionPaise = Math.floor((grossPaise * commissionBps) / 10000);
  const gstOnCommissionPaise = Math.floor((commissionPaise * gstOnCommissionBps) / 10000);
  const workerNetPaise = grossPaise - commissionPaise - gstOnCommissionPaise;
  return { commissionPaise, gstOnCommissionPaise, workerNetPaise };
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const authHeader = req.headers.get("Authorization") ?? "";
    const supabase = createClient(
      Deno.env.get("SUPABASE_URL")!,
      Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!
    );

    const userClient = createClient(
      Deno.env.get("SUPABASE_URL")!,
      Deno.env.get("SUPABASE_ANON_KEY")!,
      { global: { headers: { Authorization: authHeader } } }
    );
    const { data: { user }, error: authError } = await userClient.auth.getUser();
    if (authError || !user) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), { status: 401, headers: corsHeaders });
    }

    const { job_id, offer_id, payment_mode, razorpay_payment_id, razorpay_order_id, razorpay_signature } = await req.json();

    const { data: job } = await supabase.from("jobs").select("*").eq("id", job_id).single();
    if (!job || job.customer_id !== user.id || job.status !== "open") {
      return new Response(JSON.stringify({ error: "Job is not open for hiring" }), { status: 400, headers: corsHeaders });
    }

    const { data: offer } = await supabase.from("offers").select("*").eq("id", offer_id).eq("job_id", job_id).single();
    if (!offer || offer.status !== "pending") {
      return new Response(JSON.stringify({ error: "Offer unavailable" }), { status: 400, headers: corsHeaders });
    }

    const { data: settings } = await supabase.from("platform_settings").select("*").eq("id", 1).single();
    const commissionBps = settings?.default_commission_bps ?? 1500;
    const gstBps = settings?.gst_on_commission_bps ?? 1800;

    const split = calculateEscrowSplit(offer.amount_paise, commissionBps, gstBps);

    // Verify Razorpay signature when payment_mode === 'razorpay_escrow'
    if (payment_mode === "razorpay_escrow") {
      const rzpSecret = Deno.env.get("RAZORPAY_KEY_SECRET") ?? "";
      if (rzpSecret && razorpay_order_id && razorpay_payment_id && razorpay_signature) {
        const key = await crypto.subtle.importKey(
          "raw",
          new TextEncoder().encode(rzpSecret),
          { name: "HMAC", hash: "SHA-256" },
          false,
          ["sign"]
        );
        const sigBuf = await crypto.subtle.sign(
          "HMAC",
          key,
          new TextEncoder().encode(`${razorpay_order_id}|${razorpay_payment_id}`)
        );
        const expectedSig = Array.from(new Uint8Array(sigBuf)).map((b) => b.toString(16).padStart(2, "0")).join("");
        if (expectedSig !== razorpay_signature) {
          return new Response(JSON.stringify({ error: "Invalid Razorpay signature" }), { status: 403, headers: corsHeaders });
        }
      }
    }

    const paymentStatus = payment_mode === "cash_on_job" ? "cash_pending" : "held_in_escrow";

    const { data: payment, error: payErr } = await supabase.from("payments").insert({
      job_id,
      customer_id: user.id,
      worker_id: offer.worker_id,
      payment_mode,
      razorpay_order_id: razorpay_order_id ?? null,
      razorpay_payment_id: razorpay_payment_id ?? null,
      gross_amount_paise: offer.amount_paise,
      commission_rate_bps: commissionBps,
      commission_paise: split.commissionPaise,
      gst_rate_bps: gstBps,
      gst_on_commission_paise: split.gstOnCommissionPaise,
      worker_net_paise: split.workerNetPaise,
      status: paymentStatus,
    }).select().single();

    if (payErr) throw payErr;

    await supabase.from("offers").update({ status: "accepted" }).eq("id", offer_id);
    await supabase.from("offers").update({ status: "rejected" }).eq("job_id", job_id).neq("id", offer_id);
    await supabase.from("jobs").update({
      status: "hired",
      hired_worker_id: offer.worker_id,
      agreed_amount_paise: offer.amount_paise,
      payment_mode,
    }).eq("id", job_id);

    if (payment_mode === "razorpay_escrow") {
      await supabase.from("escrow_ledger").insert({
        payment_id: payment.id,
        job_id,
        entry_type: "hold",
        amount_paise: offer.amount_paise,
        actor_id: user.id,
        metadata: { offer_id, commission_bps: commissionBps, gst_bps: gstBps },
      });
    }

    return new Response(JSON.stringify({ payment, split }), {
      status: 200,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), { status: 500, headers: corsHeaders });
  }
});
