import { createContext, useCallback, useContext, useMemo, useSyncExternalStore } from "react";
import type { ReactNode } from "react";

export type UserRole = "student" | "teacher";

export interface EmailCredentials {
  email: string;
  name: string;
}

export interface AuthUser {
  id: string;
  username: string;
  name: string;
  email: string;
  role: UserRole;
}

interface AuthSession {
  user: AuthUser;
  accessToken: string;
  refreshToken: string;
}

interface AuthResponse {
  id: string;
  username: string;
  name: string;
  email: string;
  accessToken: string;
  refreshToken: string;
}

interface AuthContextValue {
  user: AuthUser | null;
  accessToken: string | null;
  isLoading: boolean;
  authenticateWithEmail: (credentials: EmailCredentials, role: UserRole) => Promise<AuthUser>;
  logout: () => void;
}

const AUTH_STORAGE_KEY = "eduone-auth-session";
const ACCESS_TOKEN_STORAGE_KEY = "accessToken";
const LEGACY_AUTH_STORAGE_KEY = "eduone-demo-user";
export const API_BASE_URL = (process.env.NEXT_PUBLIC_API_BASE_URL ?? "https://api-eduone.events.net.vn/api/v1").replace(/\/$/, "");
const authListeners = new Set<() => void>();

export const getDashboardPath = (role: UserRole) => role === "teacher" ? "/teacher/Dashboard" : "/student/Dashboard";

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function subscribeToAuth(callback: () => void) {
  const handleStorage = (event: StorageEvent) => {
    if (event.key === AUTH_STORAGE_KEY) callback();
  };
  authListeners.add(callback);
  window.addEventListener("storage", handleStorage);
  return () => {
    authListeners.delete(callback);
    window.removeEventListener("storage", handleStorage);
  };
}

function emitAuthChange() {
  authListeners.forEach(listener => listener());
}

function getStoredSession() {
  try {
    window.localStorage.removeItem(LEGACY_AUTH_STORAGE_KEY);
    return window.localStorage.getItem(AUTH_STORAGE_KEY);
  } catch {
    return null;
  }
}

function parseStoredSession(value: string | null | undefined): AuthSession | null {
  if (!value) return null;
  try {
    const session: unknown = JSON.parse(value);
    return isAuthSession(session) ? session : null;
  } catch {
    return null;
  }
}

function isAuthSession(value: unknown): value is AuthSession {
  if (!value || typeof value !== "object") return false;
  const session = value as Partial<AuthSession>;
  const user = session.user as Partial<AuthUser> | undefined;
  return Boolean(
    user
    && typeof user.id === "string"
    && typeof user.username === "string"
    && typeof user.name === "string"
    && typeof user.email === "string"
    && (user.role === "student" || user.role === "teacher")
    && typeof session.accessToken === "string"
    && typeof session.refreshToken === "string",
  );
}

async function readError(response: Response) {
  try {
    const body = await response.json() as { error?: string; message?: string };
    return body.message ?? body.error;
  } catch {
    return undefined;
  }
}

async function requestGoogleAuth(credentials: EmailCredentials) {
  const response = await fetch(`${API_BASE_URL}/auth/google`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(credentials),
  });

  if (!response.ok) {
    const message = await readError(response);
    throw new Error(message ?? "Không thể xác thực tài khoản. Vui lòng thử lại.");
  }

  return response.json() as Promise<AuthResponse>;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const storedValue = useSyncExternalStore(subscribeToAuth, getStoredSession, () => undefined);
  const session = useMemo(() => parseStoredSession(storedValue), [storedValue]);
  const isLoading = storedValue === undefined;

  const authenticateWithEmail = useCallback(async (credentials: EmailCredentials, selectedRole: UserRole) => {
    const auth = await requestGoogleAuth(credentials);
    const user: AuthUser = {
      id: auth.id,
      username: auth.username,
      name: auth.name,
      email: auth.email,
      role: selectedRole,
    };
    const nextSession: AuthSession = {
      user,
      accessToken: auth.accessToken,
      refreshToken: auth.refreshToken,
    };

    window.localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextSession));
    window.localStorage.setItem(ACCESS_TOKEN_STORAGE_KEY, auth.accessToken);
    window.localStorage.removeItem(LEGACY_AUTH_STORAGE_KEY);
    emitAuthChange();
    return user;
  }, []);

  const logout = useCallback(() => {
    const currentSession = parseStoredSession(getStoredSession());
    window.localStorage.removeItem(AUTH_STORAGE_KEY);
    window.localStorage.removeItem(ACCESS_TOKEN_STORAGE_KEY);
    window.localStorage.removeItem(LEGACY_AUTH_STORAGE_KEY);
    emitAuthChange();

    if (currentSession?.refreshToken) {
      void fetch(`${API_BASE_URL}/auth/logout`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ refreshToken: currentSession.refreshToken }),
      }).catch(() => undefined);
    }
  }, []);

  return (
    <AuthContext.Provider value={{
      user: session?.user ?? null,
      accessToken: session?.accessToken ?? null,
      isLoading,
      authenticateWithEmail,
      logout,
    }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth phải được sử dụng bên trong AuthProvider");
  return context;
}
