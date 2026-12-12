// Next.js + Tailwind Admin Panel for Madadgar (Phase 6 Web Reference)
// Connects to Supabase with Admin RLS / Service Role to manage worker KYC, categories,
// disputes/refunds, configurable commission %, and GMV/Escrow analytics.
"use client";

import React, { useEffect, useState } from "react";
import { createClient } from "@supabase/supabase-js";

const supabase = createClient(
  process.env.NEXT_PUBLIC_SUPABASE_URL!,
  process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!
);

interface DashboardMetrics {
  gmvInr: number;
  escrowHeldInr: number;
  commissionInr: number;
  gstInr: number;
  commissionPercent: number;
}

export default function MadadgarAdminDashboard() {
  const [metrics, setMetrics] = useState<DashboardMetrics>({
    gmvInr: 0,
    escrowHeldInr: 0,
    commissionInr: 0,
    gstInr: 0,
    commissionPercent: 15,
  });
  const [pendingWorkers, setPendingWorkers] = useState<any[]>([]);
  const [disputes, setDisputes] = useState<any[]>([]);
  const [commissionInput, setCommissionInput] = useState("15");

  async function loadDashboard() {
    const [{ data: payments }, { data: workers }, { data: openDisputes }, { data: settings }] =
      await Promise.all([
        supabase.from("payments").select("*"),
        supabase.from("workers").select("*, profiles(full_name, city, phone)").eq("verification_status", "pending"),
        supabase.from("disputes").select("*, jobs(title, agreed_amount_paise)").eq("status", "open"),
        supabase.from("platform_settings").select("*").eq("id", 1).single(),
      ]);

    const rows = payments ?? [];
    const gmv = rows.reduce((s, p) => s + Number(p.gross_amount_paise), 0) / 100;
    const held = rows.filter((p) => p.status === "held_in_escrow").reduce((s, p) => s + Number(p.gross_amount_paise), 0) / 100;
    const comm = rows.filter((p) => p.status === "released" || p.status === "cash_settled").reduce((s, p) => s + Number(p.commission_paise), 0) / 100;
    const gst = rows.filter((p) => p.status === "released" || p.status === "cash_settled").reduce((s, p) => s + Number(p.gst_on_commission_paise), 0) / 100;
    const pct = (settings?.default_commission_bps ?? 1500) / 100;

    setMetrics({ gmvInr: gmv, escrowHeldInr: held, commissionInr: comm, gstInr: gst, commissionPercent: pct });
    setCommissionInput(String(pct));
    setPendingWorkers(workers ?? []);
    setDisputes(openDisputes ?? []);
  }

  useEffect(() => {
    loadDashboard();
  }, []);

  async function decideWorker(workerId: string, approved: boolean) {
    await supabase
      .from("workers")
      .update({
        verification_status: approved ? "approved" : "rejected",
        rejection_reason: approved ? null : "Document unclear — please re-upload",
      })
      .eq("id", workerId);
    await loadDashboard();
  }

  async function saveCommission() {
    const bps = Math.round(Number(commissionInput) * 100);
    if (Number.isNaN(bps) || bps < 0 || bps > 5000) return;
    await supabase.from("platform_settings").update({ default_commission_bps: bps }).eq("id", 1);
    await loadDashboard();
  }

  return (
    <main className="min-h-screen bg-[#FAF7F2] text-[#181C22] p-8 font-sans">
      <div className="max-w-6xl mx-auto space-y-8">
        <header className="flex items-center justify-between">
          <div>
            <h1 className="text-3xl font-bold tracking-tight">Madadgar Admin Console</h1>
            <p className="text-sm text-slate-600">India Home & Vehicle Services • INR Escrow & KYC</p>
          </div>
          <div className="flex items-center gap-2 bg-white border rounded-xl px-4 py-2">
            <span className="text-sm font-medium">Commission %</span>
            <input
              type="number"
              value={commissionInput}
              onChange={(e) => setCommissionInput(e.target.value)}
              className="w-16 border rounded px-2 py-1 text-sm"
            />
            <button onClick={saveCommission} className="bg-[#D95D24] text-white px-3 py-1 rounded-lg text-sm font-semibold">
              Update
            </button>
          </div>
        </header>

        <section className="grid grid-cols-1 md:grid-cols-4 gap-4">
          {[
            { label: "Total GMV", value: `₹${metrics.gmvInr.toFixed(0)}` },
            { label: "Escrow Held", value: `₹${metrics.escrowHeldInr.toFixed(0)}` },
            { label: "Commission Earned", value: `₹${metrics.commissionInr.toFixed(0)}` },
            { label: "GST (18% on Comm)", value: `₹${metrics.gstInr.toFixed(0)}` },
          ].map((stat) => (
            <div key={stat.label} className="bg-white border rounded-2xl p-5 shadow-sm">
              <p className="text-xs uppercase tracking-wider text-slate-500">{stat.label}</p>
              <p className="text-2xl font-bold mt-2">{stat.value}</p>
            </div>
          ))}
        </section>

        <section className="bg-white border rounded-2xl p-6 space-y-4">
          <h2 className="text-lg font-semibold">Pending Worker KYC Approvals ({pendingWorkers.length})</h2>
          {pendingWorkers.map((w) => (
            <div key={w.id} className="flex items-center justify-between border-t pt-4">
              <div>
                <p className="font-semibold">{w.profiles?.full_name} • {w.profiles?.city}</p>
                <p className="text-xs text-slate-500">
                  ID: {w.govt_id_type.toUpperCase()} (•••• {w.govt_id_last4}) • Skills: {w.skills?.join(", ")}
                </p>
              </div>
              <div className="flex gap-2">
                <button onClick={() => decideWorker(w.id, true)} className="bg-emerald-700 text-white px-4 py-2 rounded-lg text-sm">
                  Approve
                </button>
                <button onClick={() => decideWorker(w.id, false)} className="bg-rose-700 text-white px-4 py-2 rounded-lg text-sm">
                  Reject
                </button>
              </div>
            </div>
          ))}
        </section>

        <section className="bg-white border rounded-2xl p-6 space-y-3">
          <h2 className="text-lg font-semibold">Open Disputes ({disputes.length})</h2>
          {disputes.map((d) => (
            <div key={d.id} className="border-t pt-3 flex justify-between items-center">
              <div>
                <p className="font-medium">{d.jobs?.title}</p>
                <p className="text-sm text-slate-600">{d.reason}</p>
              </div>
              <span className="text-xs font-semibold px-3 py-1 rounded-full bg-amber-100 text-amber-900">{d.status}</span>
            </div>
          ))}
        </section>
      </div>
    </main>
  );
}
