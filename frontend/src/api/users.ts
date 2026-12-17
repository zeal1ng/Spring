import { api } from "./client";
import type { UserDto } from "../types";

export const usersApi = {
  list: () => api<UserDto[]>("/api/users"),
  create: (payload: { username: string; password: string }) =>
    api<UserDto>("/api/users", { method: "POST", body: JSON.stringify(payload) }),
  remove: (id: number) => api<void>(`/api/users/${id}`, { method: "DELETE" })
};
