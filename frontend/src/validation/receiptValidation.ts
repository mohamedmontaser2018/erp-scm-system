import { ReceiptLineInput } from "@/services/procurementService";
import { PoLineResponse } from "@/types/api";

export interface ValidationResult {
  valid: boolean;
  errors: string[];
}

/**
 * Fast client-side feedback for the over-receipt rule (sum of receipts can
 * never exceed a PO line's ordered quantity). This is advisory only - the
 * backend enforces it atomically at the database level under concurrency,
 * which is the actual guarantee (see ReceiptService.postLine).
 */
export function validateReceiptLines(
  poLines: PoLineResponse[],
  inputs: ReceiptLineInput[]
): ValidationResult {
  const errors: string[] = [];

  inputs.forEach((input, idx) => {
    const poLine = poLines.find((l) => l.id === input.poLineId);
    if (!poLine) {
      errors.push(`Line ${idx + 1}: select a PO line.`);
      return;
    }
    const qty = Number(input.quantityReceived);
    if (!input.quantityReceived || Number.isNaN(qty) || qty <= 0) {
      errors.push(`Line ${idx + 1}: quantity received must be greater than zero.`);
      return;
    }
    const remaining = Number(poLine.orderedQuantity) - Number(poLine.receivedQuantity);
    if (qty > remaining) {
      errors.push(
        `Line ${idx + 1}: cannot receive ${qty} - only ${remaining} remains on PO line ${poLine.lineNumber}.`
      );
    }
    if (!input.subinventoryId || !input.locatorId) {
      errors.push(`Line ${idx + 1}: select a subinventory and locator.`);
    }
  });

  return { valid: errors.length === 0, errors };
}
