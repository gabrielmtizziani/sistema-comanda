import type { Metadata } from "next";
import { SaleDetailView } from "@/features/sales/sale-detail-view";

export const metadata: Metadata = { title: "Detalhes da venda" };
export default async function SalePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <SaleDetailView id={id} />;
}
