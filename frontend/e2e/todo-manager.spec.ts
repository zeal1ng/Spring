import { expect, test } from "@playwright/test";

async function login(page: import("@playwright/test").Page, username: string) {
  await page.goto("/");
  await page.getByLabel("Имя пользователя").fill(username);
  await page.getByLabel("Пароль").fill("password");
  await page.getByRole("button", { name: "Войти" }).click();
  await expect(page.getByRole("heading", { name: "Ваши задачи" })).toBeVisible();
}

test("user creates and completes a task, then logs out", async ({ page }) => {
  await login(page, "e2e-user");
  const taskTitle = `E2E task ${Date.now()}`;

  await page.getByLabel("Название").fill(taskTitle);
  await page.getByRole("button", { name: "Добавить задачу" }).click();
  const taskRow = page.locator("li.task").filter({ hasText: taskTitle });
  await expect(taskRow).toBeVisible();
  await taskRow.getByRole("checkbox").check();
  await expect(taskRow).toHaveClass(/done/);

  await page.getByRole("button", { name: "Выйти" }).click();
  await expect(page.getByRole("heading", { name: "Вход" })).toBeVisible();
});

test("a user cannot see another user's task", async ({ page }) => {
  const privateTask = `Private task ${Date.now()}`;
  await login(page, "e2e-other");
  await page.getByLabel("Название").fill(privateTask);
  await page.getByRole("button", { name: "Добавить задачу" }).click();
  await expect(page.getByText(privateTask)).toBeVisible();
  await page.getByRole("button", { name: "Выйти" }).click();

  await login(page, "e2e-user");
  await expect(page.locator("ul.task-list")).toContainText("Подходящих задач нет.");
  await expect(page.getByText(privateTask)).toHaveCount(0);
});
