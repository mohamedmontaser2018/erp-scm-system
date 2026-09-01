import { CreatePrInput } from "@/services/procurementService";

export interface ValidationResult {
  valid: boolean;
  errors: string[];
}

/**
 * Client-side pre-check mirroring the backend's @NotEmpty/@Valid rules on
 * CreatePrRequest - purely a fast-feedback UX layer. The backend still
 * re-validates and is the actual source of truth (never trust the client).
 */
export function validateCreatePr(input: CreatePrInput): ValidationResult {
  const errors: string[] = [];

  if (!input.lines || input.lines.length === 0) {
    errors.push("At least one line is required.");
  }

  input.lines?.forEach((line, idx) => {
    if (!line.itemId) errors.push(`Line ${idx + 1}: an item is required.`);
    if (!line.uomId) errors.push(`Line ${idx + 1}: a unit of measure is required.`);
    const qty = Number(line.quantity);
    if (!line.quantity || Number.isNaN(qty) || qty <= 0) {
      errors.push(`Line ${idx + 1}: quantity must be greater than zero.`);
    }
    const price = Number(line.unitPrice);
    if (!line.unitPrice || Number.isNaN(price) || price <= 0) {
      errors.push(`Line ${idx + 1}: unit price must be greater than zero.`);
    }
  });

  return { valid: errors.length === 0, errors };
}
