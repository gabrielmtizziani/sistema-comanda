import type { Metadata } from "next";
import { PrintView } from "@/features/printing/print-view";

export const metadata: Metadata = { title: "Imprimir comanda" };

export default async function PrintTabPage({ params, searchParams }: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ mode?: string }>;
}) {
  const [{ id }, { mode }] = await Promise.all([params, searchParams]);
  return <PrintView kind="tab" id={id} mode={mode === "partial" ? "partial" : "order"} />;
}
