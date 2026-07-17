import { createContext, useCallback, useContext, useMemo, useSyncExternalStore } from "react";
import type { ReactNode } from "react";

export type UserRole = "student" | "teacher";

export interface AuthUser {
  username: string;
  name: string;
  role: UserRole;
}

interface DemoAccount extends AuthUser {
  password: string;
  label: string;
}

interface AuthContextValue {
  user: AuthUser | null;
  isLoading: boolean;
  login: (username: string, password: string) => AuthUser | null;
  logout: () => void;
}

const AUTH_STORAGE_KEY = "eduone-demo-user";
const authListeners = new Set<() => void>();

export const demoAccounts: readonly DemoAccount[] = [
  { username: "student", password: "student123", name: "Tuấn Hoàng", role: "student", label: "Học sinh" },
  { username: "teacher", password: "teacher123", name: "Minh Anh", role: "teacher", label: "Giáo viên" },
];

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
    return window.localStorage.getItem(AUTH_STORAGE_KEY);
  } catch {
    return null;
  }
}

function parseStoredUser(session: string | null | undefined): AuthUser | null {
  if (!session) return null;
  try {
    const parsedUser: unknown = JSON.parse(session);
    return isAuthUser(parsedUser) ? parsedUser : null;
  } catch {
    return null;
  }
}

function isAuthUser(value: unknown): value is AuthUser {
  if (!value || typeof value !== "object") return false;
  const user = value as Partial<AuthUser>;
  return typeof user.username === "string" && typeof user.name === "string" && (user.role === "student" || user.role === "teacher");
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const storedSession = useSyncExternalStore(subscribeToAuth, getStoredSession, () => undefined);
  const user = useMemo(() => parseStoredUser(storedSession), [storedSession]);
  const isLoading = storedSession === undefined;

  const login = useCallback((username: string, password: string) => {
    const normalizedUsername = username.trim().toLowerCase();
    const account = demoAccounts.find(item => item.username === normalizedUsername && item.password === password);
    if (!account) return null;

    const authenticatedUser: AuthUser = { username: account.username, name: account.name, role: account.role };
    window.localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(authenticatedUser));
    emitAuthChange();
    return authenticatedUser;
  }, []);

  const logout = useCallback(() => {
    window.localStorage.removeItem(AUTH_STORAGE_KEY);
    emitAuthChange();
  }, []);

  return <AuthContext.Provider value={{ user, isLoading, login, logout }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth phải được sử dụng bên trong AuthProvider");
  return context;
}
