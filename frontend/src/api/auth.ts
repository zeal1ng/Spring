import { api, setAuth } from "./client";
import type { AuthResponse } from "../types";

export async function login(username: string, password: string) {
  const res = await api<AuthResponse>("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ username, password })
  });
  setAuth(res.token, res.username, res.role);
  return res;
}
