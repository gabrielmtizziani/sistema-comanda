import { apiRequest } from "@/lib/api/client";

export type StaffRole = "ADMIN" | "ATTENDANT";
export interface StaffMember {
  id: string;
  name: string;
  email: string;
  role: StaffRole;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}
export interface StaffPage {
  content: StaffMember[];
  page: number;
  totalPages: number;
  totalElements: number;
}
export interface StaffInput {
  name: string;
  email: string;
  password?: string;
  role: StaffRole;
  active: boolean;
}

export const staffApi = {
  list: (page: number) => apiRequest<StaffPage>(`/api/v1/users?page=${page}&size=20`),
  create: (input: StaffInput) => apiRequest<StaffMember>("/api/v1/users", { method: "POST", body: input }),
  update: (id: string, input: StaffInput) => apiRequest<StaffMember>(`/api/v1/users/${id}`, { method: "PUT", body: input }),
  status: (id: string, active: boolean) => apiRequest<StaffMember>(`/api/v1/users/${id}/status`, { method: "PATCH", body: { active } }),
};
