import { apiFetch } from "./apiClient";
import { PrResponse, PoResponse, ReceiptResponse } from "@/types/api";

export interface CreatePrLineInput {
  itemId: number;
  quantity: string;
  uomId: number;
  unitPrice: string;
}

export interface CreatePrInput {
  justification: string;
  lines: CreatePrLineInput[];
}

export const prService = {
  list: (status?: string) =>
    apiFetch<PrResponse[]>(`/api/purchase-requisitions${status ? `?status=${status}` : ""}`),
  get: (id: number) => apiFetch<PrResponse>(`/api/purchase-requisitions/${id}`),
  create: (input: CreatePrInput) =>
    apiFetch<PrResponse>("/api/purchase-requisitions", { method: "POST", body: input }),
  submit: (id: number) =>
    apiFetch<PrResponse>(`/api/purchase-requisitions/${id}/submit`, { method: "POST" }),
  approve: (id: number) =>
    apiFetch<PrResponse>(`/api/purchase-requisitions/${id}/approve`, { method: "POST" }),
  reject: (id: number, reason: string) =>
    apiFetch<PrResponse>(`/api/purchase-requisitions/${id}/reject`, {
      method: "POST",
      body: { reason },
    }),
};

export interface CreatePoInput {
  sourcePrId: number;
  supplierId: number;
  supplierSiteId?: number | null;
  warehouseId: number;
}

export const poService = {
  list: () => apiFetch<PoResponse[]>("/api/purchase-orders"),
  get: (id: number) => apiFetch<PoResponse>(`/api/purchase-orders/${id}`),
  create: (input: CreatePoInput) =>
    apiFetch<PoResponse>("/api/purchase-orders", { method: "POST", body: input }),
};

export interface ReceiptLineInput {
  poLineId: number;
  quantityReceived: string;
  subinventoryId: number;
  locatorId: number;
}

export const receiptService = {
  post: (purchaseOrderId: number, lines: ReceiptLineInput[]) =>
    apiFetch<ReceiptResponse>("/api/receipts", {
      method: "POST",
      body: { purchaseOrderId, lines },
    }),
  listByPo: (poId: number) => apiFetch<ReceiptResponse[]>(`/api/receipts/by-po/${poId}`),
};
