const BASE = import.meta.env.VITE_API_URL || "http://localhost:8080";

export function getToken(): string | null {
  return localStorage.getItem("token");
}

export function getRole(): string | null {
  return localStorage.getItem("role");
}

export function setAuth(token: string, username: string, role: string) {
  localStorage.setItem("token", token);
  localStorage.setItem("username", username);
  localStorage.setItem("role", role);
}

export function clearAuth() {
  localStorage.removeItem("token");
  localStorage.removeItem("username");
  localStorage.removeItem("role");
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken();
  const headers = new Headers(options.headers || {});
  if (options.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  if (token) headers.set("Authorization", `Bearer ${token}`);

  let res: Response;
  try {
    res = await fetch(`${BASE}${path}`, { ...options, headers });
  } catch {
    throw new Error("Не удалось связаться с сервером");
  }

  if (res.status === 204) return undefined as T;

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const serverMessage = data && (data.message || data.error);
    const onLoginPage = typeof window !== "undefined" && window.location.pathname === "/login";
    const sessionExpired = !onLoginPage && (
      res.status === 401 || (res.status === 403 && (!serverMessage || serverMessage === "Не авторизован"))
    );
    if (sessionExpired) {
      clearAuth();
      window.location.replace("/login");
    }
    throw new Error(sessionExpired ? "Сессия истекла, войдите снова" : serverMessage || res.statusText || `Ошибка запроса (${res.status})`);
  }
  return data as T;
}

