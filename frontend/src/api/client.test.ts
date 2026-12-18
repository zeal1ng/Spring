import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { api } from "./client";
import { server } from "../test/setup";

describe("api client", () => {
  it("sends the stored bearer token", async () => {
    localStorage.setItem("token", "session-token");
    let authorization: string | null = null;
    server.use(http.get("http://localhost:8080/api/tasks", ({ request }) => {
      authorization = request.headers.get("Authorization");
      return HttpResponse.json([]);
    }));

    await expect(api("/api/tasks")).resolves.toEqual([]);
    expect(authorization).toBe("Bearer session-token");
  });

  it("surfaces API errors on the login page", async () => {
    window.history.replaceState({}, "", "/login");
    server.use(http.post("http://localhost:8080/api/auth/login", () =>
      HttpResponse.json({ message: "Invalid username or password" }, { status: 401 })));

    await expect(api("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({ username: "alice", password: "wrong" })
    })).rejects.toThrow("Invalid username or password");
  });
});
