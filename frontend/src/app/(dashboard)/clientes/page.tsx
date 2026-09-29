import type { Metadata } from "next";
import { CustomersView } from "@/features/operations/customers-view";

export const metadata: Metadata = { title: "Clientes" };
export default function CustomersPage() { return <CustomersView />; }
