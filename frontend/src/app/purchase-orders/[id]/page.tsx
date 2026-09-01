"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { PoDetail } from "@/features/procurement/PoDetail";

export default function PurchaseOrderDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <PoDetail poId={Number(id)} />
    </RequireAuth>
  );
}
