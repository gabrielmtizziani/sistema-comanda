"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { authApi } from "@/lib/api/client";
import { tokenStore } from "@/lib/api/token-store";
import type { AuthUser } from "@/types/auth";

type AuthStatus = "loading" | "authenticated" | "unauthenticated";

interface AuthContextValue {
  user: AuthUser | null;
  status: AuthStatus;
  login: (email: string, password: string) => Promise<AuthUser>;
  logout: () => Promise<void>;
  isLoggingIn: boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [status, setStatus] = useState<AuthStatus>("loading");
  const queryClient = useQueryClient();

  useEffect(() => {
    let active = true;
    const unsubscribe = tokenStore.subscribe((token) => {
      if (active && token === null) {
        setUser(null);
        setStatus("unauthenticated");
      }
    });

    authApi
      .refresh()
      .then((session) => {
        if (!active) return;
        setUser(session.user);
        setStatus("authenticated");
      })
      .catch(() => {
        if (!active) return;
        tokenStore.set(null);
        setUser(null);
        setStatus("unauthenticated");
      });

    return () => {
      active = false;
      unsubscribe();
    };
  }, []);

  const loginMutation = useMutation({
    mutationFn: ({ email, password }: { email: string; password: string }) => authApi.login(email, password),
    onSuccess: (session) => {
      tokenStore.set(session.accessToken);
      setUser(session.user);
      setStatus("authenticated");
    },
  });

  const login = useCallback(
    async (email: string, password: string) => {
      const session = await loginMutation.mutateAsync({ email, password });
      return session.user;
    },
    [loginMutation],
  );

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } finally {
      tokenStore.set(null);
      setUser(null);
      setStatus("unauthenticated");
      queryClient.clear();
    }
  }, [queryClient]);

  const value = useMemo(
    () => ({ user, status, login, logout, isLoggingIn: loginMutation.isPending }),
    [user, status, login, logout, loginMutation.isPending],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth deve ser usado dentro de AuthProvider.");
  }
  return context;
}
