"use client";

import { useEffect, useState } from "react";
import { poService, receiptService, ReceiptLineInput } from "@/services/procurementService";
import { masterDataService } from "@/services/masterDataService";
import { PoResponse, SubinventoryDto, LocatorDto } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";
import { validateReceiptLines } from "@/validation/receiptValidation";
import { useAuth } from "@/hooks/useAuth";

export function PoDetail({ poId }: { poId: number }) {
  const [po, setPo] = useState<PoResponse | null>(null);
  const [subinventories, setSubinventories] = useState<SubinventoryDto[]>([]);
  const [locators, setLocators] = useState<LocatorDto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [receiveLineId, setReceiveLineId] = useState(0);
  const [receiveQty, setReceiveQty] = useState("");
  const [subId, setSubId] = useState(0);
  const [locId, setLocId] = useState(0);
  const { hasPermission } = useAuth();

  function reload() {
    poService.get(poId).then(setPo).catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load."));
  }

  useEffect(reload, [poId]);
  useEffect(() => {
    masterDataService.subinventories().then(setSubinventories).catch(() => setSubinventories([]));
    masterDataService.locators().then(setLocators).catch(() => setLocators([]));
  }, []);

  async function postReceipt(e: React.FormEvent) {
    e.preventDefault();
    if (!po) return;
    const input: ReceiptLineInput = {
      poLineId: receiveLineId,
      quantityReceived: receiveQty,
      subinventoryId: subId,
      locatorId: locId,
    };
    const result = validateReceiptLines(po.lines, [input]);
    if (!result.valid) {
      setError(result.errors.join(" "));
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const receipt = await receiptService.post(po.id, [input]);
      setNotice(`Posted receipt ${receipt.receiptNumber}. On-hand quantity updated atomically.`);
      setReceiveQty("");
      reload();
    } catch (e) {
      // A rejected over-receipt lands here as a 409 from the backend's
      // atomic guarded UPDATE - not a client-side estimate going stale.
      setError(e instanceof ApiError ? e.message : "Failed to post receipt.");
    } finally {
      setBusy(false);
    }
  }

  if (!po) return <ErrorBanner message={error} />;

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />
      {notice && (
        <div className="mb-4 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          {notice}
        </div>
      )}
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">{po.poNumber}</h2>
        <StatusBadge status={po.status} />
      </div>
      <dl className="mb-6 grid grid-cols-2 gap-2 text-sm">
        <dt className="text-slate-500">Supplier</dt>
        <dd>{po.supplierName}</dd>
        <dt className="text-slate-500">Warehouse</dt>
        <dd>{po.warehouseCode}</dd>
        <dt className="text-slate-500">Total amount</dt>
        <dd>{po.totalAmount}</dd>
      </dl>

      <table className="mb-6 w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">#</th>
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Ordered</th>
            <th className="py-2 pr-4">Received</th>
            <th className="py-2 pr-4">Remaining</th>
          </tr>
        </thead>
        <tbody>
          {po.lines.map((l) => (
            <tr key={l.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">{l.lineNumber}</td>
              <td className="py-2 pr-4">{l.itemCode}</td>
              <td className="py-2 pr-4">{l.orderedQuantity}</td>
              <td className="py-2 pr-4">{l.receivedQuantity}</td>
              <td className="py-2 pr-4">
                {(Number(l.orderedQuantity) - Number(l.receivedQuantity)).toString()}
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {hasPermission("RECEIPT_CREATE") && po.status !== "CLOSED" && (
        <form onSubmit={postReceipt} className="max-w-md rounded-md border border-slate-200 p-4">
          <h3 className="mb-3 text-sm font-semibold text-slate-800">Post a receipt</h3>
          <label className="mb-1 block text-sm text-slate-700">PO line</label>
          <select
            className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={receiveLineId}
            onChange={(e) => setReceiveLineId(Number(e.target.value))}
          >
            <option value={0}>Select line...</option>
            {po.lines.map((l) => (
              <option key={l.id} value={l.id}>
                Line {l.lineNumber} - {l.itemCode} ({l.receivedQuantity}/{l.orderedQuantity})
              </option>
            ))}
          </select>
          <label className="mb-1 block text-sm text-slate-700">Quantity received</label>
          <input
            className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={receiveQty}
            onChange={(e) => setReceiveQty(e.target.value)}
          />
          <label className="mb-1 block text-sm text-slate-700">Subinventory</label>
          <select
            className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={subId}
            onChange={(e) => setSubId(Number(e.target.value))}
          >
            <option value={0}>Select subinventory...</option>
            {subinventories.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name}
              </option>
            ))}
          </select>
          <label className="mb-1 block text-sm text-slate-700">Locator</label>
          <select
            className="mb-4 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={locId}
            onChange={(e) => setLocId(Number(e.target.value))}
          >
            <option value={0}>Select locator...</option>
            {locators
              .filter((l) => !subId || l.subinventoryId === subId)
              .map((l) => (
                <option key={l.id} value={l.id}>
                  {l.locatorCode}
                </option>
              ))}
          </select>
          <button
            type="submit"
            disabled={busy}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {busy ? "Posting..." : "Post receipt"}
          </button>
        </form>
      )}
    </div>
  );
}
