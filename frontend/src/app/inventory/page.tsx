"use client";

import { RequireAuth } from "@/components/RequireAuth";
import { OnhandTable } from "@/features/inventory/OnhandTable";
import { PoFulfillmentReport } from "@/features/reports/PoFulfillmentReport";

export default function InventoryPage() {
  return (
    <RequireAuth>
      <h1 className="mb-4 text-xl font-semibold">On-hand Inventory</h1>
      <div className="mb-10">
        <OnhandTable />
      </div>
      <h2 className="mb-4 text-lg font-semibold">PO Receiving Progress</h2>
      <PoFulfillmentReport />
    </RequireAuth>
  );
}
