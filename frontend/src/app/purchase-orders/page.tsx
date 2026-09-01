"use client";

import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { RequireAuth } from "@/components/RequireAuth";
import { PoList } from "@/features/procurement/PoList";
import { PoCreateForm } from "@/features/procurement/PoCreateForm";
import { useAuth } from "@/hooks/useAuth";

function PurchaseOrdersContent() {
  const searchParams = useSearchParams();
  const fromPr = searchParams.get("fromPr");
  const [showCreate, setShowCreate] = useState(!!fromPr);
  const { hasPermission } = useAuth();

  return (
    <>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Purchase Orders</h1>
        {hasPermission("PO_CREATE") && (
          <button
            onClick={() => setShowCreate((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreate ? "Close" : "New from approved PR"}
          </button>
        )}
      </div>
      {showCreate && (
        <div className="mb-8">
          <PoCreateForm defaultPrId={fromPr ? Number(fromPr) : undefined} />
        </div>
      )}
      <PoList />
    </>
  );
}

export default function PurchaseOrdersPage() {
  return (
    <RequireAuth>
      <Suspense fallback={<p className="text-slate-500">Loading...</p>}>
        <PurchaseOrdersContent />
      </Suspense>
    </RequireAuth>
  );
}
