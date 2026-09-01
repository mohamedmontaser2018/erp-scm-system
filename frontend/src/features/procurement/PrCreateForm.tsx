"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { masterDataService } from "@/services/masterDataService";
import { prService, CreatePrLineInput } from "@/services/procurementService";
import { ItemDto } from "@/types/api";
import { validateCreatePr } from "@/validation/prValidation";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

const emptyLine = (): CreatePrLineInput => ({ itemId: 0, quantity: "", uomId: 0, unitPrice: "" });

export function PrCreateForm() {
  const [items, setItems] = useState<ItemDto[]>([]);
  const [justification, setJustification] = useState("");
  const [lines, setLines] = useState<CreatePrLineInput[]>([emptyLine()]);
  const [errors, setErrors] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const router = useRouter();

  useEffect(() => {
    masterDataService.items().then(setItems).catch(() => setItems([]));
  }, []);

  function updateLine(idx: number, patch: Partial<CreatePrLineInput>) {
    setLines((prev) => prev.map((l, i) => (i === idx ? { ...l, ...patch } : l)));
  }

  function onItemChange(idx: number, itemId: number) {
    const item = items.find((i) => i.id === itemId);
    updateLine(idx, { itemId, uomId: item?.uomId ?? 0 });
  }

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    const input = { justification, lines };
    const result = validateCreatePr(input);
    if (!result.valid) {
      setErrors(result.errors);
      return;
    }
    setErrors([]);
    setSubmitting(true);
    try {
      const created = await prService.create(input);
      router.push(`/purchase-requisitions/${created.id}`);
    } catch (e) {
      setErrors([e instanceof ApiError ? e.message : "Failed to create requisition."]);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-2xl">
      <ErrorBanner message={errors.length ? errors.join(" ") : null} />
      <label className="mb-1 block text-sm font-medium text-slate-700">Justification</label>
      <textarea
        className="mb-4 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
        value={justification}
        onChange={(e) => setJustification(e.target.value)}
        rows={2}
      />

      <h3 className="mb-2 text-sm font-medium text-slate-700">Lines</h3>
      {lines.map((line, idx) => (
        <div key={idx} className="mb-3 grid grid-cols-4 gap-2">
          <select
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={line.itemId}
            onChange={(e) => onItemChange(idx, Number(e.target.value))}
          >
            <option value={0}>Select item...</option>
            {items.map((item) => (
              <option key={item.id} value={item.id}>
                {item.itemCode}
              </option>
            ))}
          </select>
          <input
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Quantity"
            value={line.quantity}
            onChange={(e) => updateLine(idx, { quantity: e.target.value })}
          />
          <input
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Unit price"
            value={line.unitPrice}
            onChange={(e) => updateLine(idx, { unitPrice: e.target.value })}
          />
          <button
            type="button"
            className="text-sm text-red-600 hover:underline"
            onClick={() => setLines((prev) => prev.filter((_, i) => i !== idx))}
          >
            Remove
          </button>
        </div>
      ))}
      <button
        type="button"
        className="mb-4 text-sm text-blue-700 hover:underline"
        onClick={() => setLines((prev) => [...prev, emptyLine()])}
      >
        + Add line
      </button>

      <div>
        <button
          type="submit"
          disabled={submitting}
          className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
        >
          {submitting ? "Creating..." : "Create requisition"}
        </button>
      </div>
    </form>
  );
}
