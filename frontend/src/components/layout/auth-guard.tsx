"use client";

import { usePathname, useRouter } from "next/navigation";
import { useEffect } from "react";
import { useAuth } from "@/features/auth/auth-context";
import styles from "./auth-guard.module.css";

export function AuthGuard({ children }: { children: React.ReactNode }) {
  const { status, user } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (status === "unauthenticated") {
      router.replace("/login");
    } else if (status === "authenticated" && user?.role === "SUPER_ADMIN" && !pathname.startsWith("/plataforma")) {
      router.replace("/plataforma");
    } else if (status === "authenticated" && user?.role !== "SUPER_ADMIN" && pathname.startsWith("/plataforma")) {
      router.replace("/dashboard");
    }
  }, [pathname, router, status, user?.role]);

  if (status !== "authenticated" || user?.role === "SUPER_ADMIN" && !pathname.startsWith("/plataforma")
      || user?.role !== "SUPER_ADMIN" && pathname.startsWith("/plataforma")) {
    return (
      <main className={styles.loading} aria-busy="true" aria-label="Validando sessão">
        <div className={styles.brandSkeleton} />
        <div className={styles.content}>
          <div className={styles.line} />
          <div className={styles.grid}>
            <div />
            <div />
            <div />
          </div>
        </div>
      </main>
    );
  }

  return children;
}
