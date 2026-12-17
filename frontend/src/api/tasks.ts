import { api } from "./client";
import type { Category, Task, TaskPriority, TaskStatus } from "../types";

export const tasksApi = {
  list: () => api<Task[]>("/api/tasks"),
  create: (payload: { title: string; body?: string; priority: TaskPriority; categoryId?: number | null }) =>
    api<Task>("/api/tasks", { method: "POST", body: JSON.stringify(payload) }),
  update: (id: number, payload: Partial<{ title: string; body: string; status: TaskStatus; priority: TaskPriority; categoryId: number | null; clearCategory: boolean }>) =>
    api<Task>(`/api/tasks/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
  toggle: (id: number) => api<Task>(`/api/tasks/${id}/toggle`, { method: "PATCH" }),
  remove: (id: number) => api<void>(`/api/tasks/${id}`, { method: "DELETE" })
};

export const categoriesApi = {
  list: () => api<Category[]>("/api/categories"),
  create: (name: string) => api<Category>("/api/categories", { method: "POST", body: JSON.stringify({ name }) }),
  remove: (id: number) => api<void>(`/api/categories/${id}`, { method: "DELETE" })
};
