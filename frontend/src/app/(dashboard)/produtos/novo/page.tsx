import type { Metadata } from "next";
import { ProductFormView } from "@/features/catalog/product-form-view";

export const metadata: Metadata = { title: "Novo produto" };
export default function NewProductPage() { return <ProductFormView />; }
