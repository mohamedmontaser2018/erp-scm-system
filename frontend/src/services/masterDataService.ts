import { apiFetch } from "./apiClient";
import {
  ItemDto,
  WarehouseDto,
  SubinventoryDto,
  LocatorDto,
  SupplierDto,
  OnhandSummaryDto,
} from "@/types/api";

export const masterDataService = {
  items: () => apiFetch<ItemDto[]>("/api/master-data/items"),
  warehouses: () => apiFetch<WarehouseDto[]>("/api/master-data/warehouses"),
  subinventories: () => apiFetch<SubinventoryDto[]>("/api/master-data/subinventories"),
  locators: () => apiFetch<LocatorDto[]>("/api/master-data/locators"),
  suppliers: () => apiFetch<SupplierDto[]>("/api/master-data/suppliers"),
};

export const reportingService = {
  onhandSummary: () => apiFetch<OnhandSummaryDto[]>("/api/reports/onhand"),
};
