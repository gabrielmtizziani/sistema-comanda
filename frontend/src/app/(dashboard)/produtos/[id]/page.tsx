import type { Metadata } from "next";
import { ProductFormView } from "@/features/catalog/product-form-view";

export const metadata: Metadata = { title: "Editar produto" };
export default async function EditProductPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <ProductFormView id={id} />;
}
