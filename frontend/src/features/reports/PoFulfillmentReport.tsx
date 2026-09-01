"use client";

import { useEffect, useState } from "react";
import { poService } from "@/services/procurementService";
import { PoResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";
import { StatusBadge } from "@/components/StatusBadge";

/**
 * Per-PO receiving progress: sum(received_quantity) / sum(ordered_quantity)
 * across lines. A lightweight operational report built entirely from data
 * the API already exposes - no new backend surface needed for this view.
 */
export function PoFulfillmentReport() {
  const [pos, setPos] = useState<PoResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    poService.list().then(setPos).catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load."));
  }, []);

  function progress(po: PoResponse) {
    const ordered = po.lines.reduce((sum, l) => sum + Number(l.orderedQuantity), 0);
    const received = po.lines.reduce((sum, l) => sum + Number(l.receivedQuantity), 0);
    if (ordered === 0) return 0;
    return Math.round((received / ordered) * 100);
  }

  return (
    <div>
      <ErrorBanner message={error} />
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">PO #</th>
            <th className="py-2 pr-4">Status</th>
            <th className="py-2 pr-4">Received %</th>
          </tr>
        </thead>
        <tbody>
          {pos.map((po) => (
            <tr key={po.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">{po.poNumber}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={po.status} />
              </td>
              <td className="py-2 pr-4">
                <div className="flex items-center gap-2">
                  <div className="h-2 w-32 overflow-hidden rounded-full bg-slate-100">
                    <div className="h-full bg-emerald-600" style={{ width: `${progress(po)}%` }} />
                  </div>
                  <span>{progress(po)}%</span>
                </div>
              </td>
            </tr>
          ))}
          {pos.length === 0 && (
            <tr>
              <td colSpan={3} className="py-6 text-center text-slate-400">
                No purchase orders yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
