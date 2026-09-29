import { apiRequest } from "@/lib/api/client";
import type { PaymentMethod } from "@/features/operations/operations-api";

export interface SaleSummary {
  id: string; number: number; tabId: string; tabNumber: number; customerName: string | null;
  tableNumber: number | null; createdByName: string; status: "COMPLETED" | "CANCELLED";
  total: number; createdAt: string; paymentMethods: PaymentMethod[];
}
export interface SaleDetail extends Omit<SaleSummary, "paymentMethods"> {
  subtotal: number; discountAmount: number; cancelledAt: string | null; cancelReason: string | null;
  items: { productId: string; productName: string; unitPrice: number; quantity: number; subtotal: number }[];
  payments: { method: PaymentMethod; amount: number; receivedAmount: number | null; changeAmount: number }[];
}
export interface SalePage { content: SaleSummary[]; page: number; size: number; totalElements: number; totalPages: number }

export const salesApi = {
  list: (params: URLSearchParams) => apiRequest<SalePage>(`/api/v1/sales?${params}`),
  detail: (id: string) => apiRequest<SaleDetail>(`/api/v1/sales/${id}`),
  byTab: (tabId: string) => apiRequest<SaleDetail>(`/api/v1/sales/by-tab/${tabId}`),
  cancel: (id: string, reason: string) => apiRequest<SaleDetail>(`/api/v1/sales/${id}/cancel`, { method: "POST", body: { reason } }),
};

export const paymentLabels: Record<PaymentMethod, string> = {
  CASH: "Dinheiro", PIX: "Pix", DEBIT_CARD: "Débito", CREDIT_CARD: "Crédito", OTHER: "Outro",
};
export const saleNumber = (number: number) => `#${String(number).padStart(6, "0")}`;
