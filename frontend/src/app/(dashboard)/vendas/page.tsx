import type { Metadata } from "next";
import { SalesListView } from "@/features/sales/sales-list-view";

export const metadata: Metadata = { title: "Vendas" };
export default function SalesPage() { return <SalesListView />; }
