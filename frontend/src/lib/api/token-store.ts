let accessToken: string | null = null;
const listeners = new Set<(token: string | null) => void>();

export const tokenStore = {
  get: () => accessToken,
  set: (token: string | null) => {
    accessToken = token;
    listeners.forEach((listener) => listener(token));
  },
  subscribe: (listener: (token: string | null) => void) => {
    listeners.add(listener);
    return () => listeners.delete(listener);
  },
};
