import { apiRequest } from "@/lib/api/client";

export interface Establishment {
  id: string;
  name: string;
  slug: string;
  active: boolean;
  adminId: string | null;
  adminName: string | null;
  adminEmail: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface EstablishmentPage {
  content: Establishment[];
  totalElements: number;
  totalPages: number;
}

export interface EstablishmentInput {
  name: string;
  slug: string;
  adminName: string;
  adminEmail: string;
  adminPassword: string;
}

export const platformApi = {
  list: (page: number) => apiRequest<EstablishmentPage>(`/api/v1/platform/tenants?page=${page}&size=20`),
  create: (input: EstablishmentInput) => apiRequest<Establishment>("/api/v1/platform/tenants", { method: "POST", body: input }),
  status: (id: string, active: boolean) => apiRequest<Establishment>(`/api/v1/platform/tenants/${id}/status`, { method: "PATCH", body: { active } }),
  resetAdminPassword: (tenantId: string, adminId: string, password: string) =>
    apiRequest<void>(`/api/v1/platform/tenants/${tenantId}/admins/${adminId}/password`, { method: "PATCH", body: { password } }),
};
