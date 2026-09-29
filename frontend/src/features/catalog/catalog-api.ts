import { apiRequest } from "@/lib/api/client";

export interface Category {
  id: string;
  name: string;
  displayOrder: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export type ProductUnit = "UNIT" | "KG" | "GRAM" | "LITER" | "ML" | "PORTION";

export interface Product {
  id: string;
  name: string;
  description: string | null;
  categoryId: string;
  categoryName: string;
  sku: string | null;
  salePrice: number;
  costPrice: number | null;
  unit: ProductUnit;
  trackStock: boolean;
  stockQuantity: number;
  minimumStock: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ProductPage {
  content: Product[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ProductInput {
  name: string;
  description: string | null;
  categoryId: string;
  sku: string | null;
  salePrice: number;
  costPrice: number | null;
  unit: ProductUnit;
  trackStock: boolean;
  minimumStock: number;
  initialStock?: number;
}

export const catalogApi = {
  categories: () => apiRequest<Category[]>("/api/v1/categories"),
  createCategory: (input: { name: string; displayOrder: number }) =>
    apiRequest<Category>("/api/v1/categories", { method: "POST", body: input }),
  updateCategory: (id: string, input: { name: string; displayOrder: number }) =>
    apiRequest<Category>(`/api/v1/categories/${id}`, { method: "PUT", body: input }),
  categoryStatus: (id: string, active: boolean) =>
    apiRequest<Category>(`/api/v1/categories/${id}/status`, { method: "PATCH", body: { active } }),
  products: (params: URLSearchParams) =>
    apiRequest<ProductPage>(`/api/v1/products?${params}`),
  product: (id: string) => apiRequest<Product>(`/api/v1/products/${id}`),
  createProduct: (input: ProductInput) =>
    apiRequest<Product>("/api/v1/products", { method: "POST", body: input }),
  updateProduct: (id: string, input: ProductInput) =>
    apiRequest<Product>(`/api/v1/products/${id}`, { method: "PUT", body: input }),
  productStatus: (id: string, active: boolean) =>
    apiRequest<Product>(`/api/v1/products/${id}/status`, { method: "PATCH", body: { active } }),
};

export const money = (value: number) => new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(value);
export const unitLabels: Record<ProductUnit, string> = {
  UNIT: "Unidade", KG: "Quilograma", GRAM: "Grama", LITER: "Litro", ML: "Mililitro", PORTION: "Porção",
};
