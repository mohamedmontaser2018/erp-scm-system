"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { PrDetail } from "@/features/procurement/PrDetail";

export default function PurchaseRequisitionDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <PrDetail prId={Number(id)} />
    </RequireAuth>
  );
}
