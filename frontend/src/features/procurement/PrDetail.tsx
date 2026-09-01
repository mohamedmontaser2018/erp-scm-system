"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { prService } from "@/services/procurementService";
import { PrResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";
import { useAuth } from "@/hooks/useAuth";

export function PrDetail({ prId }: { prId: number }) {
  const [pr, setPr] = useState<PrResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [rejectReason, setRejectReason] = useState("");
  const { hasPermission } = useAuth();
  const router = useRouter();

  function reload() {
    prService.get(prId).then(setPr).catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load."));
  }

  useEffect(reload, [prId]);

  async function act(action: () => Promise<PrResponse>) {
    setBusy(true);
    setError(null);
    try {
      const updated = await action();
      setPr(updated);
    } catch (e) {
      // A 409 here is the real backend guard talking - either an optimistic
      // lock conflict, an invalid state transition, or an approval-limit
      // rejection. Surface the backend's message verbatim.
      setError(e instanceof ApiError ? e.message : "Action failed.");
    } finally {
      setBusy(false);
    }
  }

  if (!pr) {
    return error ? <ErrorBanner message={error} /> : <p className="text-slate-500">Loading...</p>;
  }

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">{pr.prNumber}</h2>
        <StatusBadge status={pr.status} />
      </div>
      <dl className="mb-6 grid grid-cols-2 gap-2 text-sm">
        <dt className="text-slate-500">Requester</dt>
        <dd>{pr.requesterUsername}</dd>
        <dt className="text-slate-500">Justification</dt>
        <dd>{pr.justification || "-"}</dd>
        <dt className="text-slate-500">Total amount</dt>
        <dd>{pr.totalAmount}</dd>
        {pr.rejectionReason && (
          <>
            <dt className="text-slate-500">Rejection reason</dt>
            <dd>{pr.rejectionReason}</dd>
          </>
        )}
      </dl>

      <table className="mb-6 w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">#</th>
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Qty</th>
            <th className="py-2 pr-4">Unit price</th>
            <th className="py-2 pr-4">Amount</th>
          </tr>
        </thead>
        <tbody>
          {pr.lines.map((l) => (
            <tr key={l.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">{l.lineNumber}</td>
              <td className="py-2 pr-4">{l.itemCode}</td>
              <td className="py-2 pr-4">
                {l.quantity} {l.uomCode}
              </td>
              <td className="py-2 pr-4">{l.unitPrice}</td>
              <td className="py-2 pr-4">{l.lineAmount}</td>
            </tr>
          ))}
        </tbody>
      </table>

      <div className="flex flex-wrap gap-2">
        {pr.status === "DRAFT" && (
          <button
            disabled={busy}
            onClick={() => act(() => prService.submit(pr.id))}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm text-white disabled:opacity-50"
          >
            Submit for approval
          </button>
        )}
        {pr.status === "PENDING_APPROVAL" && hasPermission("PR_APPROVE") && (
          <>
            <button
              disabled={busy}
              onClick={() => act(() => prService.approve(pr.id))}
              className="rounded-md bg-emerald-700 px-4 py-2 text-sm text-white disabled:opacity-50"
            >
              Approve
            </button>
            <input
              className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              placeholder="Rejection reason"
              value={rejectReason}
              onChange={(e) => setRejectReason(e.target.value)}
            />
            <button
              disabled={busy || !rejectReason}
              onClick={() => act(() => prService.reject(pr.id, rejectReason))}
              className="rounded-md bg-red-700 px-4 py-2 text-sm text-white disabled:opacity-50"
            >
              Reject
            </button>
          </>
        )}
        {pr.status === "APPROVED" && hasPermission("PO_CREATE") && (
          <button
            onClick={() => router.push(`/purchase-orders?fromPr=${pr.id}`)}
            className="rounded-md bg-blue-700 px-4 py-2 text-sm text-white"
          >
            Convert to purchase order
          </button>
        )}
      </div>
    </div>
  );
}
