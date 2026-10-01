import { apiRequest } from "@/lib/api/client";

export interface TenantSettings {
  name: string;
  tradeName: string | null;
  taxId: string | null;
  phone: string | null;
  whatsapp: string | null;
  address: string | null;
  logoUrl: string | null;
  printWidthMm: 58 | 80;
  requireOpenCash: boolean;
}

export const settingsApi = {
  get: () => apiRequest<TenantSettings>("/api/v1/settings"),
  update: (body: TenantSettings) =>
    apiRequest<TenantSettings>("/api/v1/settings", { method: "PUT", body }),
};
