import { http, HttpResponse } from "msw";
import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { server } from "../test/setup";
import LoginPage from "./LoginPage";

function renderLogin() {
  window.history.replaceState({}, "", "/login");
  return render(
    <MemoryRouter initialEntries={["/login"]}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<h1>Задачи пользователя</h1>} />
      </Routes>
    </MemoryRouter>
  );
}

describe("LoginPage", () => {
  it("stores authentication and navigates after a successful login", async () => {
    const user = userEvent.setup();
    server.use(http.post("http://localhost:8080/api/auth/login", () =>
      HttpResponse.json({ token: "jwt-token", username: "alice", role: "USER" })));
    renderLogin();

    await user.type(screen.getByLabelText("Имя пользователя"), "alice");
    await user.type(screen.getByLabelText("Пароль"), "secret1");
    await user.click(screen.getByRole("button", { name: "Войти" }));

    expect(await screen.findByRole("heading", { name: "Задачи пользователя" })).toBeInTheDocument();
    expect(localStorage.getItem("token")).toBe("jwt-token");
    expect(localStorage.getItem("username")).toBe("alice");
    expect(localStorage.getItem("role")).toBe("USER");
  });

  it("shows a server error and leaves the user on the login form", async () => {
    const user = userEvent.setup();
    server.use(http.post("http://localhost:8080/api/auth/login", () =>
      HttpResponse.json({ message: "Invalid username or password" }, { status: 401 })));
    renderLogin();

    await user.type(screen.getByLabelText("Имя пользователя"), "alice");
    await user.type(screen.getByLabelText("Пароль"), "wrongpass");
    await user.click(screen.getByRole("button", { name: "Войти" }));

    expect(await screen.findByText("Invalid username or password")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Вход" })).toBeInTheDocument();
    expect(localStorage.getItem("token")).toBeNull();
  });

  it("requires a username and password before submitting", () => {
    renderLogin();
    fireEvent.click(screen.getByRole("button", { name: "Войти" }));

    expect(screen.getByLabelText("Имя пользователя")).toBeInvalid();
    expect(screen.getByLabelText("Пароль")).toBeInvalid();
  });
});
