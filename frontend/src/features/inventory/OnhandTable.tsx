"use client";

import { useEffect, useState } from "react";
import { reportingService } from "@/services/masterDataService";
import { OnhandSummaryDto } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function OnhandTable() {
  const [rows, setRows] = useState<OnhandSummaryDto[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    reportingService
      .onhandSummary()
      .then(setRows)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load on-hand quantities."));
  }, []);

  return (
    <div>
      <ErrorBanner message={error} />
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Warehouse</th>
            <th className="py-2 pr-4">Subinventory</th>
            <th className="py-2 pr-4">Locator</th>
            <th className="py-2 pr-4">Quantity</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r, idx) => (
            <tr key={idx} className="border-b border-slate-100">
              <td className="py-2 pr-4">{r.itemCode}</td>
              <td className="py-2 pr-4">{r.warehouseCode}</td>
              <td className="py-2 pr-4">{r.subCode}</td>
              <td className="py-2 pr-4">{r.locatorCode}</td>
              <td className="py-2 pr-4 font-medium">{r.quantity}</td>
            </tr>
          ))}
          {rows.length === 0 && (
            <tr>
              <td colSpan={5} className="py-6 text-center text-slate-400">
                No on-hand inventory yet - post a receipt to see quantities here.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
