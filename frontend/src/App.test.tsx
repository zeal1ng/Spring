import { http, HttpResponse } from "msw";
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { server } from "./test/setup";
import App from "./App";

describe("application routes", () => {
  it("redirects unauthenticated visitors to login", async () => {
    render(<MemoryRouter initialEntries={["/"]}><App /></MemoryRouter>);

    expect(await screen.findByRole("heading", { name: "Вход" })).toBeInTheDocument();
  });

  it("shows protected task routes after authentication", async () => {
    localStorage.setItem("token", "valid-token");
    localStorage.setItem("role", "USER");
    server.use(
      http.get("http://localhost:8080/api/tasks", () => HttpResponse.json([])),
      http.get("http://localhost:8080/api/categories", () => HttpResponse.json([]))
    );
    render(<MemoryRouter initialEntries={["/"]}><App /></MemoryRouter>);

    expect(await screen.findByRole("heading", { name: "Ваши задачи" })).toBeInTheDocument();
  });
});
