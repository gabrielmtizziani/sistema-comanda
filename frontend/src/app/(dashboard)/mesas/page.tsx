import type { Metadata } from "next";
import { TablesView } from "@/features/operations/tables-view";

export const metadata: Metadata = { title: "Mesas" };
export default function TablesPage() { return <TablesView />; }
