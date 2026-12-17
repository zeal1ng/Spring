export type TaskStatus = "INCOMPLETED" | "COMPLETED";
export type TaskPriority = "LOW" | "NORMAL" | "HIGH";

export interface Task {
  id: number;
  title: string;
  body: string | null;
  status: TaskStatus;
  priority: TaskPriority;
  categoryId: number | null;
  categoryName: string | null;
  createdAt: string;
  completedAt: string | null;
}

export interface Category {
  id: number;
  name: string;
}

export interface AuthResponse {
  token: string;
  username: string;
  role: "ADMIN" | "USER";
}

export interface UserDto {
  id: number;
  username: string;
}
