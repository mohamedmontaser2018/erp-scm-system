"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { masterDataService } from "@/services/masterDataService";
import { poService } from "@/services/procurementService";
import { SupplierDto, WarehouseDto } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function PoCreateForm({ defaultPrId }: { defaultPrId?: number }) {
  const [suppliers, setSuppliers] = useState<SupplierDto[]>([]);
  const [warehouses, setWarehouses] = useState<WarehouseDto[]>([]);
  const [sourcePrId, setSourcePrId] = useState(defaultPrId ?? 0);
  const [supplierId, setSupplierId] = useState(0);
  const [warehouseId, setWarehouseId] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const router = useRouter();

  useEffect(() => {
    masterDataService.suppliers().then(setSuppliers).catch(() => setSuppliers([]));
    masterDataService.warehouses().then(setWarehouses).catch(() => setWarehouses([]));
  }, []);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!sourcePrId || !supplierId || !warehouseId) {
      setError("Approved PR id, supplier and warehouse are all required.");
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      const po = await poService.create({ sourcePrId, supplierId, warehouseId });
      router.push(`/purchase-orders/${po.id}`);
    } catch (e) {
      // A 409 here means the PR wasn't APPROVED, or a PO already exists for it -
      // the backend's real state-machine guard, not a UI convention.
      setError(e instanceof ApiError ? e.message : "Failed to create purchase order.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-md">
      <ErrorBanner message={error} />
      <label className="mb-1 block text-sm font-medium text-slate-700">Approved PR ID</label>
      <input
        className="mb-3 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        type="number"
        value={sourcePrId || ""}
        onChange={(e) => setSourcePrId(Number(e.target.value))}
      />

      <label className="mb-1 block text-sm font-medium text-slate-700">Supplier</label>
      <select
        className="mb-3 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        value={supplierId}
        onChange={(e) => setSupplierId(Number(e.target.value))}
      >
        <option value={0}>Select supplier...</option>
        {suppliers.map((s) => (
          <option key={s.id} value={s.id}>
            {s.name}
          </option>
        ))}
      </select>

      <label className="mb-1 block text-sm font-medium text-slate-700">Warehouse</label>
      <select
        className="mb-4 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        value={warehouseId}
        onChange={(e) => setWarehouseId(Number(e.target.value))}
      >
        <option value={0}>Select warehouse...</option>
        {warehouses.map((w) => (
          <option key={w.id} value={w.id}>
            {w.name}
          </option>
        ))}
      </select>

      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
      >
        {submitting ? "Creating..." : "Create purchase order"}
      </button>
    </form>
  );
}
