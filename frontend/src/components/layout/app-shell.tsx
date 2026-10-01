"use client";

import {
  Archive,
  BarChart3,
  Building2,
  Boxes,
  ChevronRight,
  CircleDollarSign,
  ClipboardList,
  LayoutDashboard,
  LogOut,
  Menu,
  Package,
  Settings,
  ShoppingBag,
  Tags,
  Users,
  Utensils,
  X,
} from "lucide-react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { useAuth } from "@/features/auth/auth-context";
import type { UserRole } from "@/types/auth";
import { Brand } from "./brand";
import styles from "./app-shell.module.css";

interface NavigationItem {
  label: string;
  href: string;
  icon: React.ComponentType<{ size?: number; strokeWidth?: number }>;
  roles?: UserRole[];
}

const navigationGroups: { label: string; items: NavigationItem[] }[] = [
  {
    label: "Operação",
    items: [
      { label: "Dashboard", href: "/dashboard", icon: LayoutDashboard },
      { label: "Comandas", href: "/comandas", icon: ClipboardList },
      { label: "Mesas", href: "/mesas", icon: Utensils },
      { label: "Clientes", href: "/clientes", icon: Users },
    ],
  },
  {
    label: "Gestão",
    items: [
      { label: "Produtos", href: "/produtos", icon: Package, roles: ["ADMIN"] },
      { label: "Categorias", href: "/categorias", icon: Tags, roles: ["ADMIN"] },
      { label: "Estoque", href: "/estoque", icon: Boxes, roles: ["ADMIN"] },
      { label: "Caixa", href: "/caixa", icon: CircleDollarSign },
      { label: "Vendas", href: "/vendas", icon: ShoppingBag, roles: ["ADMIN"] },
      { label: "Relatórios", href: "/relatorios", icon: BarChart3, roles: ["ADMIN"] },
    ],
  },
  {
    label: "Administração",
    items: [
      { label: "Funcionários", href: "/funcionarios", icon: Archive, roles: ["ADMIN"] },
      { label: "Configurações", href: "/configuracoes", icon: Settings, roles: ["ADMIN"] },
    ],
  },
];

const platformNavigation: { label: string; items: NavigationItem[] }[] = [
  { label: "Plataforma", items: [{ label: "Estabelecimentos", href: "/plataforma", icon: Building2, roles: ["SUPER_ADMIN"] }] },
];

const routeTitles: Record<string, string> = {
  dashboard: "Dashboard",
  comandas: "Comandas",
  mesas: "Mesas",
  produtos: "Produtos",
  categorias: "Categorias",
  estoque: "Estoque",
  clientes: "Clientes",
  caixa: "Caixa",
  vendas: "Vendas",
  relatorios: "Relatórios",
  funcionarios: "Funcionários",
  configuracoes: "Configurações",
  plataforma: "Estabelecimentos",
};

export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { user, logout } = useAuth();
  const role = user?.role;
  const [menuOpen, setMenuOpen] = useState(false);
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const menuButtonRef = useRef<HTMLButtonElement>(null);
  const closeButtonRef = useRef<HTMLButtonElement>(null);
  const wasMenuOpen = useRef(false);

  useEffect(() => {
    document.body.style.overflow = menuOpen ? "hidden" : "";
    if (menuOpen) closeButtonRef.current?.focus();
    else if (wasMenuOpen.current) menuButtonRef.current?.focus();
    wasMenuOpen.current = menuOpen;
    const onKeyDown = (event: KeyboardEvent) => {
      if (menuOpen && event.key === "Escape") {
        setMenuOpen(false);
      }
    };
    const desktop = window.matchMedia("(min-width: 1025px)");
    const onDesktop = () => { if (desktop.matches) setMenuOpen(false); };
    document.addEventListener("keydown", onKeyDown);
    desktop.addEventListener("change", onDesktop);
    return () => {
      document.body.style.overflow = "";
      document.removeEventListener("keydown", onKeyDown);
      desktop.removeEventListener("change", onDesktop);
    };
  }, [menuOpen]);

  useEffect(() => {
    if (process.env.NODE_ENV !== "development" || !role) return;

    const controller = new AbortController();
    const groups = role === "SUPER_ADMIN" ? platformNavigation : navigationGroups;
    const routes = groups.flatMap((group) => group.items)
      .filter((item) => !item.roles || item.roles.includes(role))
      .map((item) => item.href);

    const warmRoutes = async () => {
      for (const href of routes) {
        if (controller.signal.aborted) break;
        try {
          const response = await fetch(href, { signal: controller.signal });
          await response.body?.cancel();
        } catch {
          // A navegação continua funcionando mesmo se o aquecimento falhar.
        }
      }
    };

    const timer = window.setTimeout(() => { void warmRoutes(); }, 250);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [role]);

  const pageTitle = useMemo(() => routeTitles[pathname.split("/")[1]] ?? "GoUp Comandas", [pathname]);
  const initials = user?.name
    .split(" ")
    .slice(0, 2)
    .map((part) => part[0])
    .join("")
    .toUpperCase();

  async function handleLogout() {
    setIsLoggingOut(true);
    try {
      await logout();
    } finally {
      router.replace("/login");
    }
  }

  return (
    <div className={styles.shell}>
      <a className={styles.skipLink} href="#main-content">Pular para conteúdo</a>
      {menuOpen && <button className={styles.backdrop} onClick={() => setMenuOpen(false)} aria-label="Fechar menu" />}

      <aside id="primary-sidebar" className={`${styles.sidebar} ${menuOpen ? styles.sidebarOpen : ""}`} aria-label="Menu principal">
        <div className={styles.sidebarHeader}>
          <Brand inverse />
          <button ref={closeButtonRef} className={styles.mobileClose} onClick={() => setMenuOpen(false)} aria-label="Fechar menu">
            <X size={21} />
          </button>
        </div>

        <nav className={styles.navigation}>
          {(user?.role === "SUPER_ADMIN" ? platformNavigation : navigationGroups).map((group) => {
            const visibleItems = group.items.filter((item) => !item.roles || (user && item.roles.includes(user.role)));
            if (!visibleItems.length) return null;

            return (
              <div className={styles.navGroup} key={group.label}>
                <span className={styles.navLabel}>{group.label}</span>
                {visibleItems.map((item) => {
                  const Icon = item.icon;
                  const active = pathname === item.href || (item.href !== "/dashboard" && pathname.startsWith(`${item.href}/`));
                  return (
                    <Link
                      className={`${styles.navItem} ${active ? styles.active : ""}`}
                      href={item.href}
                      prefetch={true}
                      key={item.href}
                      onClick={() => setMenuOpen(false)}
                      aria-current={active ? "page" : undefined}
                    >
                      <Icon size={19} strokeWidth={active ? 2.3 : 1.8} />
                      <span>{item.label}</span>
                      {active && <ChevronRight className={styles.chevron} size={16} />}
                    </Link>
                  );
                })}
              </div>
            );
          })}
        </nav>

        <div className={styles.sidebarFooter}>
          <div className={styles.shiftStatus}>
            <span />
            Sistema operacional
          </div>
          <span>GoUp Comandas · MVP</span>
        </div>
      </aside>

      <div className={styles.mainColumn} inert={menuOpen}>
        <header className={styles.header}>
          <div className={styles.headerTitle}>
            <button ref={menuButtonRef} className={styles.menuButton} onClick={() => setMenuOpen(true)} aria-label="Abrir menu" aria-expanded={menuOpen} aria-controls="primary-sidebar">
              <Menu size={22} />
            </button>
            <div>
              <strong>{pageTitle}</strong>
            </div>
          </div>

          <div className={styles.userArea}>
            <div className={styles.avatar} aria-hidden="true">{initials}</div>
            <div className={styles.userText}>
              <strong>{user?.name}</strong>
              <span>{user?.role === "SUPER_ADMIN" ? "Super admin" : user?.role === "ADMIN" ? "Administrador" : "Atendente"}</span>
            </div>
            <button className={styles.logout} onClick={handleLogout} disabled={isLoggingOut} aria-label="Sair da conta">
              <LogOut size={19} />
              <span>{isLoggingOut ? "Saindo..." : "Sair"}</span>
            </button>
          </div>
        </header>

        <main id="main-content" className={styles.content} tabIndex={-1}>{children}</main>
      </div>
    </div>
  );
}
