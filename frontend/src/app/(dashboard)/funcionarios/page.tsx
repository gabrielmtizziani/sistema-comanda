import type { Metadata } from "next";
import { StaffView } from "@/features/staff/staff-view";

export const metadata: Metadata = { title: "Funcionários" };
export default function StaffPage() { return <StaffView />; }
