// Mirrors the backend's DTOs (com.erpscm.dto.*) 1:1 so the web app never
// talks to Postgres directly - only ever to the Spring Boot REST API.

export type PrStatus = "DRAFT" | "PENDING_APPROVAL" | "APPROVED" | "REJECTED";
export type PoStatus = "OPEN" | "PARTIALLY_RECEIVED" | "CLOSED";

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  username: string;
  permissions: string[];
}

export interface PrLineResponse {
  id: number;
  lineNumber: number;
  itemId: number;
  itemCode: string;
  quantity: string;
  uomCode: string;
  unitPrice: string;
  lineAmount: string;
}

export interface PrResponse {
  id: number;
  prNumber: string;
  requesterId: number;
  requesterUsername: string;
  justification: string | null;
  totalAmount: string;
  status: PrStatus;
  approvedById: number | null;
  approvedAt: string | null;
  rejectionReason: string | null;
  version: number;
  lines: PrLineResponse[];
}

export interface PoLineResponse {
  id: number;
  lineNumber: number;
  itemId: number;
  itemCode: string;
  orderedQuantity: string;
  receivedQuantity: string;
  uomCode: string;
  unitPrice: string;
  lineAmount: string;
  status: string;
}

export interface PoResponse {
  id: number;
  poNumber: string;
  sourcePrId: number;
  supplierId: number;
  supplierName: string;
  warehouseId: number;
  warehouseCode: string;
  totalAmount: string;
  status: PoStatus;
  version: number;
  lines: PoLineResponse[];
}

export interface ReceiptLineResponse {
  id: number;
  poLineId: number;
  itemId: number;
  itemCode: string;
  quantityReceived: string;
  subCode: string;
  locatorCode: string;
}

export interface ReceiptResponse {
  id: number;
  receiptNumber: string;
  purchaseOrderId: number;
  poNumber: string;
  receivedById: number;
  receivedAt: string;
  status: string;
  lines: ReceiptLineResponse[];
}

export interface ItemDto {
  id: number;
  itemCode: string;
  description: string;
  categoryId: number;
  uomId: number;
  uomCode: string;
}

export interface WarehouseDto {
  id: number;
  warehouseCode: string;
  name: string;
}

export interface SubinventoryDto {
  id: number;
  warehouseId: number;
  subCode: string;
  name: string;
}

export interface LocatorDto {
  id: number;
  subinventoryId: number;
  locatorCode: string;
}

export interface SupplierDto {
  id: number;
  supplierCode: string;
  name: string;
}

export interface OnhandSummaryDto {
  itemId: number;
  itemCode: string;
  warehouseCode: string;
  subCode: string;
  locatorCode: string;
  quantity: string;
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  details: string[];
}
