"use client";

import Link from "next/link";
import { useAuth } from "@/features/auth/auth-context";
import styles from "./catalog.module.css";

export function AdminCatalogGuard({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  if (user?.role !== "ADMIN") {
    return <section className={styles.empty}><h1>Acesso restrito</h1><p>Esta área é exclusiva do administrador do estabelecimento.</p><Link href="/dashboard">Voltar ao dashboard</Link></section>;
  }
  return children;
}
