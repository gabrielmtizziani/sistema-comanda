import { apiRequest } from "@/lib/api/client";

export interface LowStock { productId: string; name: string; quantity: number; minimumStock: number }
export interface RecentTab { id: string; number: number; tableNumber: number | null; customerName: string | null; status: "OPEN" | "WAITING_PAYMENT"; total: number; openedAt: string }
export interface DashboardData { openTabs: number; salesToday: number | null; ordersToday: number | null; averageTicket: number | null; lowStockProducts: LowStock[]; recentTabs: RecentTab[]; paymentSummary: Record<string, number> }
export interface DailySale { date: string; orders: number; revenue: number }
export interface SalesSummary { from: string; to: string; orders: number; revenue: number; averageTicket: number; daily: DailySale[] }
export interface TopProducts { from: string; to: string; products: { productId: string; name: string; quantity: number; revenue: number }[] }
export interface PaymentMethods { from: string; to: string; total: number; methods: { method: string; amount: number; percentage: number }[] }

export const reportsApi = {
  dashboard: () => apiRequest<DashboardData>("/api/v1/dashboard"),
  salesSummary: (params: URLSearchParams) => apiRequest<SalesSummary>(`/api/v1/reports/sales-summary?${params}`),
  topProducts: (params: URLSearchParams) => apiRequest<TopProducts>(`/api/v1/reports/top-products?${params}`),
  paymentMethods: (params: URLSearchParams) => apiRequest<PaymentMethods>(`/api/v1/reports/payment-methods?${params}`),
};

export function localDay() {
  return new Intl.DateTimeFormat("sv-SE", { timeZone: "America/Sao_Paulo", year: "numeric", month: "2-digit", day: "2-digit" }).format(new Date());
}
export function shiftDay(day: string, amount: number) {
  const date = new Date(`${day}T12:00:00Z`);
  date.setUTCDate(date.getUTCDate() + amount);
  return date.toISOString().slice(0, 10);
}
