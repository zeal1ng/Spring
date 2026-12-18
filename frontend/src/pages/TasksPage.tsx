import { FormEvent, useEffect, useMemo, useState } from "react";
import Layout from "../components/Layout";
import { categoriesApi, tasksApi } from "../api/tasks";
import { usersApi } from "../api/users";
import { getRole } from "../api/client";
import type { Category, Task, TaskPriority, UserDto } from "../types";

const priorities: TaskPriority[] = ["LOW", "NORMAL", "HIGH"];
const priorityLabels: Record<TaskPriority, string> = {
  LOW: "Низкий",
  NORMAL: "Обычный",
  HIGH: "Высокий",
};

function dayKey(d: Date) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function last14Days() {
  const days: string[] = [];
  const now = new Date();
  for (let i = 13; i >= 0; i--) {
    const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i);
    days.push(dayKey(d));
  }
  return days;
}

function shortDay(key: string) {
  const [y, m, d] = key.split("-").map(Number);
  return new Date(y, m - 1, d).toLocaleDateString("ru-RU", { day: "2-digit", month: "2-digit" });
}

function StatsChart({ tasks }: { tasks: Task[] }) {
  const days = useMemo(() => last14Days(), []);
  const data = useMemo(() => {
    return days.map((day) => {
      const created = tasks.filter((t) => dayKey(new Date(t.createdAt)) === day).length;
      const completed = tasks.filter((t) => t.completedAt && dayKey(new Date(t.completedAt)) === day).length;
      return { day, created, completed };
    });
  }, [days, tasks]);

  const max = Math.max(1, ...data.map((d) => Math.max(d.created, d.completed)));
  const w = 520;
  const h = 220;
  const pad = { l: 32, r: 12, t: 12, b: 34 };
  const iw = w - pad.l - pad.r;
  const ih = h - pad.t - pad.b;
  const x = (i: number) => pad.l + (i * iw) / Math.max(1, data.length - 1);
  const y = (v: number) => pad.t + ih - (v / max) * ih;
  const line = (key: "created" | "completed") =>
    data.map((d, i) => `${i === 0 ? "M" : "L"} ${x(i).toFixed(1)} ${y(d[key]).toFixed(1)}`).join(" ");
  const yTicks = Array.from({ length: max + 1 }, (_, i) => i).slice(0, 6);
  const tickVals = yTicks.length === max + 1 ? yTicks : [0, Math.round(max / 2), max].filter((v, i, a) => a.indexOf(v) === i);

  return (
    <div>
      <div className="chart-legend">
        <span className="legend-item"><span className="dot created" />Создано</span>
        <span className="legend-item"><span className="dot completed" />Выполнено</span>
      </div>
      <svg viewBox={`0 0 ${w} ${h}`} className="chart-svg" aria-label="График задач за 2 недели">
        {tickVals.map((v) => (
          <g key={v}>
            <line x1={pad.l} y1={y(v)} x2={w - pad.r} y2={y(v)} stroke="#eceef3" />
            <text x={pad.l - 8} y={y(v) + 4} textAnchor="end" fontSize="10" fill="#8a90a0">{v}</text>
          </g>
        ))}
        {data.map((d, i) => (i % 2 === 0 || i === data.length - 1) ? (
          <text key={d.day} x={x(i)} y={h - 8} textAnchor="middle" fontSize="9" fill="#8a90a0">{shortDay(d.day)}</text>
        ) : null)}
        <path d={line("created")} fill="none" stroke="#3b6fd6" strokeWidth="2.2" />
        <path d={line("completed")} fill="none" stroke="#3a9d6a" strokeWidth="2.2" />
        {data.map((d, i) => (
          <g key={d.day}>
            <circle cx={x(i)} cy={y(d.created)} r="2.8" fill="#3b6fd6" />
            <circle cx={x(i)} cy={y(d.completed)} r="2.8" fill="#3a9d6a" />
          </g>
        ))}
      </svg>
    </div>
  );
}

export default function TasksPage() {
  const isAdmin = getRole() === "ADMIN";
  const [tasks, setTasks] = useState<Task[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [users, setUsers] = useState<UserDto[]>([]);
  const [selectedUserId, setSelectedUserId] = useState<number | null>(null);
  const [employeeTasks, setEmployeeTasks] = useState<Task[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);


  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [priority, setPriority] = useState<TaskPriority>("NORMAL");
  const [categoryId, setCategoryId] = useState<string>("");
  const [newCategory, setNewCategory] = useState("");
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | "all">("all");
  const [filter, setFilter] = useState<"all" | "open" | "done">("all");
  const [query, setQuery] = useState("");

  const [newEmpName, setNewEmpName] = useState("");
  const [newEmpPass, setNewEmpPass] = useState("");

  const [editingId, setEditingId] = useState<number | null>(null);
  const [editTitle, setEditTitle] = useState("");
  const [editBody, setEditBody] = useState("");
  const [editPriority, setEditPriority] = useState<TaskPriority>("NORMAL");
  const [editCategoryId, setEditCategoryId] = useState<string>("");

  async function load() {
    setLoading(true);
    setError(null);
    try {
      const [t, c] = await Promise.all([tasksApi.list(), categoriesApi.list()]);
      setTasks(t);
      setCategories(c);
      if (isAdmin) {
        const u = await usersApi.list();
        setUsers(u);
      }
    } catch (e: any) {
      setError(e.message || "Не удалось загрузить данные");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, []);

  const selectedUser = users.find(u => u.id === selectedUserId);
  const displayTasks = selectedUserId !== null ? employeeTasks : tasks;

  const visible = useMemo(() => {
    return displayTasks.filter(t => {
      if (selectedUserId === null && selectedCategoryId !== "all" && t.categoryId !== selectedCategoryId) return false;
      if (filter === "open" && t.status !== "INCOMPLETED") return false;
      if (filter === "done" && t.status !== "COMPLETED") return false;
      if (query && !`${t.title} ${t.body || ""}`.toLowerCase().includes(query.toLowerCase())) return false;
      return true;
    });
  }, [displayTasks, filter, query, selectedCategoryId, selectedUserId]);

  async function onCreate(e: FormEvent) {

    e.preventDefault();
    if (!title.trim()) return;
    try {
      const created = await tasksApi.create({
        title: title.trim(),
        body: body.trim() || undefined,
        priority,
        categoryId: categoryId ? Number(categoryId) : null
      });
      setTasks(prev => [created, ...prev]);
      setTitle(""); setBody(""); setPriority("NORMAL"); setCategoryId("");
    } catch (e: any) { setError(e.message); }
  }

  async function onToggle(id: number) {
    try {
      const updated = await tasksApi.toggle(id);
      setTasks(prev => prev.map(t => t.id === id ? updated : t));
    } catch (e: any) { setError(e.message); }
  }

  async function onDelete(id: number) {
    try {
      await tasksApi.remove(id);
      setTasks(prev => prev.filter(t => t.id !== id));
    } catch (e: any) { setError(e.message); }
  }

  function startEdit(t: Task) {
    setEditingId(t.id);
    setEditTitle(t.title);
    setEditBody(t.body || "");
    setEditPriority(t.priority);
    setEditCategoryId(t.categoryId ? String(t.categoryId) : "");
  }

  async function onSaveEdit(id: number) {
    if (!editTitle.trim()) return;
    try {
      const updated = await tasksApi.update(id, {
        title: editTitle.trim(),
        body: editBody.trim(),
        priority: editPriority,
        categoryId: editCategoryId ? Number(editCategoryId) : undefined,
        clearCategory: !editCategoryId
      });
      setTasks(prev => prev.map(t => t.id === id ? updated : t));
      setEditingId(null);
    } catch (e: any) { setError(e.message); }
  }

  async function onAddCategory(e: FormEvent) {
    e.preventDefault();
    if (!newCategory.trim()) return;
    try {
      const c = await categoriesApi.create(newCategory.trim());
      setCategories(prev => [...prev, c].sort((a,b)=>a.name.localeCompare(b.name, "ru")));
      setNewCategory("");
    } catch (e: any) { setError(e.message); }
  }

  async function onDeleteCategory(id: number) {
    try {
      await categoriesApi.remove(id);
      setCategories(prev => prev.filter(c => c.id !== id));
      setTasks(prev => prev.map(t => t.categoryId === id ? { ...t, categoryId: null, categoryName: null } : t));
      if (selectedCategoryId === id) setSelectedCategoryId("all");
      if (categoryId === String(id)) setCategoryId("");
    } catch (e: any) { setError(e.message); }
  }

  async function onAddUser(e: FormEvent) {
    e.preventDefault();
    if (!newEmpName.trim() || !newEmpPass.trim()) return;
    try {
      const u = await usersApi.create({ username: newEmpName.trim(), password: newEmpPass });
      setUsers(prev => [...prev, u].sort((a,b)=>a.username.localeCompare(b.username, "ru")));
      setNewEmpName(""); setNewEmpPass("");
    } catch (e: any) { setError(e.message); }
  }

  async function onDeleteUser(id: number) {
    try {
      await usersApi.remove(id);
      setUsers(prev => prev.filter(u => u.id !== id));
      if (selectedUserId === id) showMyTasks();
    } catch (e: any) { setError(e.message); }
  }

  function showMyTasks() {
    setSelectedUserId(null);
    setEmployeeTasks([]);
    setSelectedCategoryId("all");
  }

  async function onSelectUser(id: number) {
    if (selectedUserId === id) {
      showMyTasks();
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const t = await usersApi.tasks(id);
      setEmployeeTasks(t);
      setSelectedUserId(id);
      setSelectedCategoryId("all");
    } catch (e: any) { setError(e.message || "Не удалось загрузить задачи сотрудника"); }
    finally { setLoading(false); }
  }

  return (

    <Layout>
      <div className="page-head">
        <div>
          <h1>{selectedUser ? `Задачи сотрудника ${selectedUser.username}` : "Ваши задачи"}</h1>
          <p className="muted">{selectedUser ? "Просмотр задач выбранного сотрудника." : "Планируйте, отслеживайте и завершайте важное."}</p>
        </div>
        <div className="stats">
          <span className="pill">{displayTasks.filter(t=>t.status==="INCOMPLETED").length} активных</span>
          <span className="pill muted-pill">{displayTasks.filter(t=>t.status==="COMPLETED").length} готово</span>
        </div>
      </div>


      {error && <div className="error banner">{error}</div>}

      <div className="workspace">
        <aside className="card sidebar">
          <h2>Категории</h2>
          <ul className="cat-list">
            <li className={`cat-item cat-select ${selectedUserId === null && selectedCategoryId === "all" ? "active" : ""}`} onClick={() => setSelectedCategoryId("all")}>

              <span>Все категории</span>
              <span className="muted small">{tasks.length}</span>
            </li>
            {categories.map(c => (
              <li key={c.id} className={`cat-item cat-select ${selectedUserId === null && selectedCategoryId === c.id ? "active" : ""}`} onClick={() => setSelectedCategoryId(c.id)}>

                <span className="cat-name">{c.name}</span>
                <div className="cat-actions">
                  <span className="muted small">{tasks.filter(t => t.categoryId === c.id).length}</span>
                  <button className="icon-btn" title="Удалить категорию" onClick={(e) => { e.stopPropagation(); onDeleteCategory(c.id); }}>×</button>
                </div>
              </li>
            ))}
            {categories.length === 0 && <li className="muted small">Категорий пока нет.</li>}
          </ul>
          <form className="row add-row" onSubmit={onAddCategory}>
            <input className="grow" value={newCategory} onChange={e=>setNewCategory(e.target.value)} placeholder="Новая категория" maxLength={100} />
            <button className="btn" type="submit">+</button>
          </form>

          {isAdmin && (
            <>
              <hr className="sep" />
              <h2>Сотрудники</h2>
              <ul className="cat-list">
                <li className={`cat-item cat-select ${selectedUserId === null ? "active" : ""}`} onClick={showMyTasks}>
                  <span>Мои задачи</span>
                </li>
                {users.map(u => (
                  <li key={u.id} className={`cat-item cat-select ${selectedUserId === u.id ? "active" : ""}`} onClick={() => onSelectUser(u.id)}>
                    <span className="cat-name">{u.username}</span>
                    <button className="icon-btn" title="Удалить сотрудника" onClick={(e) => { e.stopPropagation(); onDeleteUser(u.id); }}>×</button>
                  </li>
                ))}
                {users.length === 0 && <li className="muted small">Сотрудников пока нет.</li>}
              </ul>
              <form className="stack add-emp" onSubmit={onAddUser}>

                <input value={newEmpName} onChange={e=>setNewEmpName(e.target.value)} placeholder="Логин сотрудника" minLength={3} maxLength={50} />
                <div className="row">
                  <input className="grow" type="password" value={newEmpPass} onChange={e=>setNewEmpPass(e.target.value)} placeholder="Пароль" minLength={6} maxLength={100} />
                  <button className="btn" type="submit">+</button>
                </div>
              </form>
            </>
          )}
        </aside>

        <section className="card main-col">
          {selectedUserId === null ? (
            <>
              <h2>Новая задача</h2>
              <form className="stack" onSubmit={onCreate}>
                <label>Название<input value={title} onChange={e=>setTitle(e.target.value)} placeholder="Что нужно сделать?" required maxLength={200} /></label>
                <label>Описание<textarea value={body} onChange={e=>setBody(e.target.value)} placeholder="Дополнительные заметки" rows={3} maxLength={5000} /></label>
                <div className="row">
                  <label className="grow">Приоритет
                    <select value={priority} onChange={e=>setPriority(e.target.value as TaskPriority)}>
                      {priorities.map(p => <option key={p} value={p}>{priorityLabels[p]}</option>)}
                    </select>
                  </label>
                  <label className="grow">Категория
                    <select value={categoryId} onChange={e=>setCategoryId(e.target.value)}>
                      <option value="">Без категории</option>
                      {categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                    </select>
                  </label>
                </div>
                <button className="btn primary" type="submit">Добавить задачу</button>
              </form>
            </>
          ) : (
            <p className="muted small">Просмотр задач сотрудника. Изменять задачи может только их владелец.</p>
          )}

          <hr className="sep" />
          <div className="list-head">

            <h2>{selectedUser ? `Задачи ${selectedUser.username}` : "Задачи"}</h2>
            <div className="filters">
              <input className="search" placeholder="Поиск..." value={query} onChange={e=>setQuery(e.target.value)} />
              <select value={filter} onChange={e=>setFilter(e.target.value as any)}>
                <option value="all">Все</option>
                <option value="open">Активные</option>
                <option value="done">Готовые</option>
              </select>
            </div>
          </div>

          {loading ? <p className="muted">Загрузка...</p> : (

            <ul className="task-list">
              {visible.map(t => (
                <li key={t.id} className={`task ${t.status === "COMPLETED" ? "done" : ""}`}>
                  <label className="check">
                    <input type="checkbox" checked={t.status === "COMPLETED"} disabled={selectedUserId !== null} onChange={() => onToggle(t.id)} />
                    <span />
                  </label>
                  <div className="task-main">

                    {editingId === t.id ? (
                      <div className="edit-form">
                        <input value={editTitle} onChange={e=>setEditTitle(e.target.value)} maxLength={200} />
                        <textarea value={editBody} onChange={e=>setEditBody(e.target.value)} rows={2} maxLength={5000} placeholder="Описание" />
                        <div className="row">
                          <select className="grow" value={editPriority} onChange={e=>setEditPriority(e.target.value as TaskPriority)}>
                            {priorities.map(p => <option key={p} value={p}>{priorityLabels[p]}</option>)}
                          </select>
                          <select className="grow" value={editCategoryId} onChange={e=>setEditCategoryId(e.target.value)}>
                            <option value="">Без категории</option>
                            {categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                          </select>
                        </div>
                        <div className="row edit-actions">
                          <button className="btn primary" type="button" onClick={() => onSaveEdit(t.id)}>Сохранить</button>
                          <button className="btn" type="button" onClick={() => setEditingId(null)}>Отмена</button>
                        </div>
                      </div>
                    ) : (
                      <>
                        <div className="task-title-row">
                          <span className="task-title">{t.title}</span>
                          <span className={`badge p-${t.priority.toLowerCase()}`}>{priorityLabels[t.priority]}</span>
                          {t.categoryName && <span className="badge cat">{t.categoryName}</span>}
                        </div>
                        {t.body && <p className="task-body">{t.body}</p>}
                        <div className="task-meta muted small">
                          <span>Создано: {new Date(t.createdAt).toLocaleString("ru-RU")}</span>
                          {t.completedAt && <span> · Готово: {new Date(t.completedAt).toLocaleString("ru-RU")}</span>}
                        </div>
                      </>
                    )}
                  </div>
                  {selectedUserId === null && (
                    <div className="task-actions">
                      {editingId !== t.id && <button className="icon-btn" title="Редактировать" onClick={() => startEdit(t)}>✎</button>}
                      <button className="icon-btn danger" title="Удалить задачу" onClick={() => onDelete(t.id)}>×</button>
                    </div>
                  )}
                </li>
              ))}

              {visible.length === 0 && <li className="muted empty">Подходящих задач нет.</li>}
            </ul>
          )}
        </section>

        <aside className="card chart-card">
          <h2>Статистика за 2 недели</h2>
          <p className="muted small chart-sub">Созданные и выполненные задачи по дням</p>
          <StatsChart tasks={displayTasks} />
          <div className="chart-summary">
            <div className="summary-item">
              <span className="summary-num">{displayTasks.filter(t => {
                const d = new Date(t.createdAt); const from = new Date(); from.setDate(from.getDate() - 13); from.setHours(0,0,0,0); return d >= from;
              }).length}</span>
              <span className="muted small">создано</span>
            </div>
            <div className="summary-item">
              <span className="summary-num green">{displayTasks.filter(t => {
                if (!t.completedAt) return false; const d = new Date(t.completedAt); const from = new Date(); from.setDate(from.getDate() - 13); from.setHours(0,0,0,0); return d >= from;

              }).length}</span>
              <span className="muted small">выполнено</span>
            </div>
          </div>
        </aside>
      </div>
    </Layout>
  );
}
