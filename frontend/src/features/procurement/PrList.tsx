"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { prService } from "@/services/procurementService";
import { PrResponse, PrStatus } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

const STATUS_FILTERS: (PrStatus | "ALL")[] = ["ALL", "DRAFT", "PENDING_APPROVAL", "APPROVED", "REJECTED"];

export function PrList() {
  const [prs, setPrs] = useState<PrResponse[]>([]);
  const [filter, setFilter] = useState<PrStatus | "ALL">("ALL");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    // Standard data-fetch-on-dependency-change effect (re-fetch whenever the
    // status filter changes): the "reset to loading, then resolve" pair is
    // an intentional, idiomatic use of an effect for synchronizing with the
    // API, not a derived-state anti-pattern.
    /* eslint-disable react-hooks/set-state-in-effect */
    setLoading(true);
    prService
      .list(filter === "ALL" ? undefined : filter)
      .then(setPrs)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load requisitions."))
      .finally(() => setLoading(false));
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [filter]);

  return (
    <div>
      <div className="mb-4 flex gap-2">
        {STATUS_FILTERS.map((s) => (
          <button
            key={s}
            onClick={() => setFilter(s)}
            className={`rounded-md px-3 py-1.5 text-sm ${
              filter === s ? "bg-slate-900 text-white" : "bg-slate-100 text-slate-700 hover:bg-slate-200"
            }`}
          >
            {s.replaceAll("_", " ")}
          </button>
        ))}
      </div>
      <ErrorBanner message={error} />
      {loading ? (
        <p className="text-slate-500">Loading...</p>
      ) : (
        <table className="w-full border-collapse text-sm">
          <thead>
            <tr className="border-b border-slate-200 text-left text-slate-500">
              <th className="py-2 pr-4">PR #</th>
              <th className="py-2 pr-4">Requester</th>
              <th className="py-2 pr-4">Total</th>
              <th className="py-2 pr-4">Status</th>
            </tr>
          </thead>
          <tbody>
            {prs.map((pr) => (
              <tr key={pr.id} className="border-b border-slate-100 hover:bg-slate-50">
                <td className="py-2 pr-4">
                  <Link href={`/purchase-requisitions/${pr.id}`} className="text-blue-700 hover:underline">
                    {pr.prNumber}
                  </Link>
                </td>
                <td className="py-2 pr-4">{pr.requesterUsername}</td>
                <td className="py-2 pr-4">{pr.totalAmount}</td>
                <td className="py-2 pr-4">
                  <StatusBadge status={pr.status} />
                </td>
              </tr>
            ))}
            {prs.length === 0 && (
              <tr>
                <td colSpan={4} className="py-6 text-center text-slate-400">
                  No requisitions found.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}
