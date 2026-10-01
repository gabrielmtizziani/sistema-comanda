import { apiRequest } from "@/lib/api/client";

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }
export interface Stock { productId: string; productName: string; sku: string | null; stockQuantity: number; minimumStock: number; lowStock: boolean; active: boolean }
export interface StockMovement { id: string; productId: string; productName: string; type: string; quantity: number; previousQuantity: number; newQuantity: number; reason: string | null; referenceType: string | null; referenceId: string | null; costAmount: number | null; createdBy: string; createdAt: string }
export interface CashMovement { id: string; type: string; amount: number; paymentMethod: string | null; saleId: string | null; reason: string | null; createdBy: string; createdAt: string }
export interface CashPaymentLine { method: string; sales: number; refunds: number; net: number }
export interface CashPaymentSummary { methods: CashPaymentLine[]; sales: number; refunds: number; net: number }
export interface CashRegister { id: string; status: "OPEN" | "CLOSED"; openingAmount: number; expectedAmount: number; countedAmount: number | null; differenceAmount: number | null; openedAt: string; closedAt: string | null; movements: CashMovement[]; paymentSummary: CashPaymentSummary | null }

export const financeApi = {
  stock: (lowStock: boolean, page: number) => apiRequest<Page<Stock>>(`/api/v1/inventory?lowStock=${lowStock}&page=${page}&size=20`),
  stockMovements: (productId: string | null, page: number) => apiRequest<Page<StockMovement>>(`/api/v1/inventory/movements?page=${page}&size=20${productId ? `&productId=${productId}` : ""}`),
  entry: (body: { productId: string; quantity: number; cost: number | null; reason: string }) => apiRequest<StockMovement>("/api/v1/inventory/entries", { method: "POST", body }),
  adjustment: (body: { productId: string; newQuantity: number; reason: string }) => apiRequest<StockMovement>("/api/v1/inventory/adjustments", { method: "POST", body }),
  currentCash: async () => (await apiRequest<CashRegister | null>("/api/v1/cash-register/current")) ?? null,
  cashHistory: (page: number) => apiRequest<{ content: CashRegister[]; totalPages: number; totalElements: number }>(`/api/v1/cash-register/history/page?page=${page}&size=20`),
  cashHistoryDetail: (id: string) => apiRequest<CashRegister>(`/api/v1/cash-register/history/${id}`),
  openCash: (openingAmount: number) => apiRequest<CashRegister>("/api/v1/cash-register/open", { method: "POST", body: { openingAmount } }),
  cashMove: (type: "supply" | "withdrawal", amount: number, reason: string) => apiRequest<CashRegister>(`/api/v1/cash-register/${type}`, { method: "POST", body: { amount, reason } }),
  closeCash: (countedCash: number) => apiRequest<CashRegister>("/api/v1/cash-register/close", { method: "POST", body: { countedCash } }),
};
