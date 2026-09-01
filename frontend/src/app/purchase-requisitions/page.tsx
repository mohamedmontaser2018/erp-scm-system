"use client";

import { useState } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { PrList } from "@/features/procurement/PrList";
import { PrCreateForm } from "@/features/procurement/PrCreateForm";
import { useAuth } from "@/hooks/useAuth";

export default function PurchaseRequisitionsPage() {
  const [showCreate, setShowCreate] = useState(false);
  const { hasPermission } = useAuth();

  return (
    <RequireAuth>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Purchase Requisitions</h1>
        {hasPermission("PR_CREATE") && (
          <button
            onClick={() => setShowCreate((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreate ? "Close" : "New requisition"}
          </button>
        )}
      </div>
      {showCreate && (
        <div className="mb-8">
          <PrCreateForm />
        </div>
      )}
      <PrList />
    </RequireAuth>
  );
}
