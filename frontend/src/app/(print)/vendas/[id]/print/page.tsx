import type { Metadata } from "next";
import { PrintView } from "@/features/printing/print-view";

export const metadata: Metadata = { title: "Imprimir comprovante" };

export default async function PrintSalePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <PrintView kind="sale" id={id} />;
}
