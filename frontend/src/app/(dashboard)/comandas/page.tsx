import type { Metadata } from "next";
import { TabsView } from "@/features/operations/tabs-view";

export const metadata: Metadata = { title: "Comandas" };
export default async function TabsPage({ searchParams }: { searchParams: Promise<{ tableId?: string; newTableId?: string; new?: string }> }) {
  const { tableId, newTableId, new: openNew } = await searchParams;
  return <TabsView initialTableFilter={tableId ?? ""} initialNewTableId={newTableId ?? ""} initialNew={openNew === "1"} />;
}
