"use client";

import Link from "next/link";
import { useAuth } from "@/hooks/useAuth";

export function NavBar() {
  const { isAuthenticated, username, logout } = useAuth();

  if (!isAuthenticated) return null;

  return (
    <nav className="border-b border-slate-200 bg-white px-6 py-3 flex items-center justify-between">
      <div className="flex items-center gap-6">
        <span className="font-semibold text-slate-900">ERP SCM</span>
        <Link href="/purchase-requisitions" className="text-sm text-slate-600 hover:text-slate-900">
          Requisitions
        </Link>
        <Link href="/purchase-orders" className="text-sm text-slate-600 hover:text-slate-900">
          Purchase Orders
        </Link>
        <Link href="/inventory" className="text-sm text-slate-600 hover:text-slate-900">
          Inventory
        </Link>
      </div>
      <div className="flex items-center gap-4 text-sm text-slate-600">
        <span>{username}</span>
        <button onClick={logout} className="text-slate-500 hover:text-slate-900 underline">
          Log out
        </button>
      </div>
    </nav>
  );
}
