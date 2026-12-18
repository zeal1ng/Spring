import { http, HttpResponse } from "msw";
import { fireEvent, render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it } from "vitest";
import { server } from "../test/setup";
import TasksPage from "./TasksPage";

const task = {
  id: 1,
  title: "Write tests",
  body: "Cover the task flow",
  status: "INCOMPLETED",
  priority: "HIGH",
  categoryId: null,
  categoryName: null,
  createdAt: "2026-12-17T10:00:00Z",
  completedAt: null
};

const employeeTask = {
  ...task,
  id: 7,
  title: "Employee task",
  body: "Assigned work"
};

function renderTasksPage() {
  return render(<MemoryRouter><TasksPage /></MemoryRouter>);
}

describe("TasksPage", () => {
  beforeEach(() => {
    localStorage.setItem("token", "test-token");
    localStorage.setItem("username", "alice");
    localStorage.setItem("role", "USER");
    server.use(
      http.get("http://localhost:8080/api/tasks", () => HttpResponse.json([task])),
      http.get("http://localhost:8080/api/categories", () => HttpResponse.json([]))
    );
  });

  it("creates a task, toggles it, and clears authentication on logout", async () => {
    const user = userEvent.setup();
    server.use(
      http.post("http://localhost:8080/api/tasks", async ({ request }) => {
        const payload = await request.json() as { title: string };
        return HttpResponse.json({ ...task, id: 2, title: payload.title });
      }),
      http.patch("http://localhost:8080/api/tasks/1/toggle", () =>
        HttpResponse.json({ ...task, status: "COMPLETED", completedAt: "2026-12-18T10:00:00Z" }))
    );
    renderTasksPage();

    await screen.findByText("Write tests");
    await user.type(screen.getByLabelText("Название"), "Ship test suite");
    await user.click(screen.getByRole("button", { name: "Добавить задачу" }));
    expect(await screen.findByText("Ship test suite")).toBeInTheDocument();

    const taskRow = screen.getByText("Write tests").closest("li");
    expect(taskRow).not.toBeNull();
    await user.click(within(taskRow as HTMLElement).getByRole("checkbox"));
    expect(taskRow).toHaveClass("done");

    await user.click(screen.getByRole("button", { name: "Выйти" }));
    expect(localStorage.getItem("token")).toBeNull();
  });

  it("adds a category and filters displayed tasks by search text", async () => {
    const user = userEvent.setup();
    server.use(
      http.post("http://localhost:8080/api/categories", async ({ request }) => {
        const payload = await request.json() as { name: string };
        return HttpResponse.json({ id: 5, name: payload.name });
      })
    );
    renderTasksPage();

    await screen.findByText("Write tests");
    await user.type(screen.getByPlaceholderText("Новая категория"), "Work");
    await user.click(screen.getByRole("button", { name: "+" }));
    expect(await screen.findByText("Work", { selector: ".cat-name" })).toBeInTheDocument();

    await user.type(screen.getByPlaceholderText("Поиск..."), "not present");
    expect(screen.getByText("Подходящих задач нет.")).toBeInTheDocument();
  });

  it("shows API failures instead of hiding them", async () => {
    server.use(
      http.get("http://localhost:8080/api/tasks", () =>
        HttpResponse.json({ message: "Database unavailable" }, { status: 503 }))
    );
    renderTasksPage();

    expect(await screen.findByText("Database unavailable")).toBeInTheDocument();
  });

  it("loads the employee list for administrators", async () => {
    localStorage.setItem("role", "ADMIN");
    server.use(
      http.get("http://localhost:8080/api/users", () =>
        HttpResponse.json([{ id: 4, username: "employee" }]))
    );
    renderTasksPage();

    expect(await screen.findByText("employee")).toBeInTheDocument();
  });

  it("shows the selected employee's tasks and returns to own tasks", async () => {
    const user = userEvent.setup();
    localStorage.setItem("role", "ADMIN");
    server.use(
      http.get("http://localhost:8080/api/users", () =>
        HttpResponse.json([{ id: 4, username: "employee" }])),
      http.get("http://localhost:8080/api/users/4/tasks", () =>
        HttpResponse.json([employeeTask]))
    );
    renderTasksPage();

    await user.click(await screen.findByText("employee"));
    expect(await screen.findByText("Employee task")).toBeInTheDocument();
    expect(screen.queryByText("Write tests")).not.toBeInTheDocument();

    await user.click(screen.getByText("Мои задачи"));
    expect(await screen.findByText("Write tests")).toBeInTheDocument();
  });

  it("does not submit an empty task title", async () => {
    renderTasksPage();
    await screen.findByText("Write tests");
    fireEvent.click(screen.getByRole("button", { name: "Добавить задачу" }));

    expect(screen.getByLabelText("Название")).toBeInvalid();
  });
});
