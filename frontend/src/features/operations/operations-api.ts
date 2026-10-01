import { apiRequest } from "@/lib/api/client";

export interface Customer {
  id: string; name: string; phone: string | null; cpf: string | null; notes: string | null;
  active: boolean; createdAt: string; updatedAt: string;
}
export interface RestaurantTable {
  id: string; number: number; name: string | null; status: "FREE" | "OCCUPIED" | "RESERVED" | "INACTIVE";
  active: boolean; createdAt: string; updatedAt: string;
}
export type TabStatus = "OPEN" | "WAITING_PAYMENT" | "CLOSED" | "CANCELLED";
export type DiscountType = "FIXED" | "PERCENTAGE";
export interface TabItem {
  id: string; productId: string; productNameSnapshot: string; unitPrice: number; quantity: number;
  subtotal: number; notes: string | null; status: "ACTIVE" | "CANCELLED";
  createdAt: string; cancelledAt: string | null; cancelReason: string | null;
}
export interface Tab {
  id: string; number: number; customerId: string | null; customerName: string | null;
  tableId: string | null; tableNumber: number | null; status: TabStatus;
  subtotal: number; discountType: DiscountType | null; discountValue: number | null;
  discountAmount: number; discountReason: string | null; total: number; notes: string | null;
  openedAt: string; cancelledAt: string | null; cancelReason: string | null; items: TabItem[];
}
export interface TabPage { content: Tab[]; page: number; size: number; totalElements: number; totalPages: number; }
export type PaymentMethod = "CASH" | "PIX" | "DEBIT_CARD" | "CREDIT_CARD" | "OTHER";
export interface Tender { method: PaymentMethod; amount: number; receivedAmount?: number }
export interface ClosedSale { saleId: string; saleNumber: number; tabId: string; tabNumber: number; subtotal: number; discount: number; total: number; payments: (Tender & { receivedAmount: number | null; changeAmount: number })[]; closedAt: string }

export const operationsApi = {
  customers: () => apiRequest<Customer[]>("/api/v1/customers"),
  customer: (id: string) => apiRequest<Customer>(`/api/v1/customers/${id}`),
  createCustomer: (body: { name: string; phone: string | null; notes: string | null }) =>
    apiRequest<Customer>("/api/v1/customers", { method: "POST", body }),
  updateCustomer: (id: string, body: { name: string; phone: string | null; cpf: string | null; notes: string | null }) =>
    apiRequest<Customer>(`/api/v1/customers/${id}`, { method: "PUT", body }),
  customerStatus: (id: string, active: boolean) =>
    apiRequest<Customer>(`/api/v1/customers/${id}/status`, { method: "PATCH", body: { active } }),
  tables: () => apiRequest<RestaurantTable[]>("/api/v1/tables"),
  createTable: (body: { number: number; name: string | null }) =>
    apiRequest<RestaurantTable>("/api/v1/tables", { method: "POST", body }),
  updateTable: (id: string, body: { number: number; name: string | null }) =>
    apiRequest<RestaurantTable>(`/api/v1/tables/${id}`, { method: "PUT", body }),
  tableStatus: (id: string, status: RestaurantTable["status"]) =>
    apiRequest<RestaurantTable>(`/api/v1/tables/${id}/status`, { method: "PATCH", body: { status } }),
  tabs: (params: URLSearchParams) => apiRequest<TabPage>(`/api/v1/tabs?${params}`),
  tab: (id: string) => apiRequest<Tab>(`/api/v1/tabs/${id}`),
  openTab: (body: { customerId: string | null; tableId: string | null; notes: string | null }) =>
    apiRequest<Tab>("/api/v1/tabs", { method: "POST", body }),
  addItem: (id: string, body: { productId: string; quantity: number; notes: string | null }) =>
    apiRequest<Tab>(`/api/v1/tabs/${id}/items`, { method: "POST", body }),
  updateItem: (id: string, itemId: string, body: { quantity: number; notes: string | null }) =>
    apiRequest<Tab>(`/api/v1/tabs/${id}/items/${itemId}`, { method: "PATCH", body }),
  cancelItem: (id: string, itemId: string, reason: string) =>
    apiRequest<Tab>(`/api/v1/tabs/${id}/items/${itemId}/cancel`, { method: "POST", body: { reason } }),
  discount: (id: string, body: { type: DiscountType | null; value: number | null; reason: string | null }) =>
    apiRequest<Tab>(`/api/v1/tabs/${id}/discount`, { method: "POST", body }),
  transfer: (id: string, tableId: string | null) =>
    apiRequest<Tab>(`/api/v1/tabs/${id}/transfer-table`, { method: "POST", body: { tableId } }),
  waitPayment: (id: string) => apiRequest<Tab>(`/api/v1/tabs/${id}/wait-payment`, { method: "POST" }),
  reopenTab: (id: string) => apiRequest<Tab>(`/api/v1/tabs/${id}/reopen`, { method: "POST" }),
  cancelTab: (id: string, reason: string) =>
    apiRequest<Tab>(`/api/v1/tabs/${id}/cancel`, { method: "POST", body: { reason } }),
  closeTab: (id: string, payments: Tender[], idempotencyKey: string) =>
    apiRequest<ClosedSale>(`/api/v1/tabs/${id}/close`, { method: "POST", body: { payments }, headers: { "Idempotency-Key": idempotencyKey } }),
};

export const tabNumber = (number: number) => `#${String(number).padStart(6, "0")}`;
export const statusLabel: Record<TabStatus, string> = {
  OPEN: "Aberta", WAITING_PAYMENT: "Aguardando pagamento", CLOSED: "Fechada", CANCELLED: "Cancelada",
};
export const tableStatusLabel: Record<RestaurantTable["status"], string> = {
  FREE: "Livre", OCCUPIED: "Ocupada", RESERVED: "Reservada", INACTIVE: "Inativa",
};
