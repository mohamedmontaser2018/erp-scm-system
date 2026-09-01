"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { poService } from "@/services/procurementService";
import { PoResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function PoList() {
  const [pos, setPos] = useState<PoResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    poService
      .list()
      .then(setPos)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load purchase orders."));
  }, []);

  return (
    <div>
      <ErrorBanner message={error} />
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">PO #</th>
            <th className="py-2 pr-4">Supplier</th>
            <th className="py-2 pr-4">Warehouse</th>
            <th className="py-2 pr-4">Total</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {pos.map((po) => (
            <tr key={po.id} className="border-b border-slate-100 hover:bg-slate-50">
              <td className="py-2 pr-4">
                <Link href={`/purchase-orders/${po.id}`} className="text-blue-700 hover:underline">
                  {po.poNumber}
                </Link>
              </td>
              <td className="py-2 pr-4">{po.supplierName}</td>
              <td className="py-2 pr-4">{po.warehouseCode}</td>
              <td className="py-2 pr-4">{po.totalAmount}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={po.status} />
              </td>
            </tr>
          ))}
          {pos.length === 0 && (
            <tr>
              <td colSpan={5} className="py-6 text-center text-slate-400">
                No purchase orders yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
