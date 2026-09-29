import type { Metadata } from "next";
import { TabDetailView } from "@/features/operations/tab-detail-view";

export const metadata: Metadata = { title: "Comanda" };
export default async function TabPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <TabDetailView id={id} />;
}
