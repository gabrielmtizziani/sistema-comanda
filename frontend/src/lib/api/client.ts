import type { ApiErrorBody, LoginResponse } from "@/types/auth";
import { tokenStore } from "./token-store";

const API_URL = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080")
  .replace(/\/$/, "")
  .replace(/\/api\/v1$/, "");

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    public readonly body?: ApiErrorBody,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

let refreshPromise: Promise<LoginResponse> | null = null;

async function parseResponse<T>(response: Response): Promise<T> {
  if (response.status === 204) {
    return undefined as T;
  }

  const body = (await response.json().catch(() => undefined)) as ApiErrorBody | T | undefined;

  if (!response.ok) {
    const errorBody = body as ApiErrorBody | undefined;
    throw new ApiError(errorBody?.message ?? "Não foi possível concluir a solicitação.", response.status, errorBody);
  }

  return body as T;
}

async function refreshSession(): Promise<LoginResponse> {
  if (!refreshPromise) {
    refreshPromise = fetch(`${API_URL}/api/v1/auth/refresh`, {
      method: "POST",
      credentials: "include",
      headers: { Accept: "application/json" },
    })
      .then(parseResponse<LoginResponse>)
      .then((session) => {
        tokenStore.set(session.accessToken);
        return session;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
}

interface RequestOptions extends Omit<RequestInit, "body"> {
  body?: unknown;
  retryOnUnauthorized?: boolean;
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers = new Headers(options.headers);
  headers.set("Accept", "application/json");

  if (options.body !== undefined) {
    headers.set("Content-Type", "application/json");
  }

  const token = tokenStore.get();
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  const response = await fetch(`${API_URL}${path}`, {
    ...options,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
    credentials: "include",
    headers,
  });

  const canRefresh = options.retryOnUnauthorized !== false && !path.startsWith("/api/v1/auth/");
  if (response.status === 401 && canRefresh) {
    try {
      await refreshSession();
    } catch {
      tokenStore.set(null);
      throw new ApiError("Sua sessão expirou. Entre novamente.", 401);
    }

    return apiRequest<T>(path, { ...options, retryOnUnauthorized: false });
  }

  return parseResponse<T>(response);
}

export const authApi = {
  login: (email: string, password: string) =>
    apiRequest<LoginResponse>("/api/v1/auth/login", {
      method: "POST",
      body: { email, password },
      retryOnUnauthorized: false,
    }),
  refresh: refreshSession,
  logout: () =>
    apiRequest<void>("/api/v1/auth/logout", {
      method: "POST",
      retryOnUnauthorized: false,
    }),
};
