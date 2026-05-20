import { useEffect, useMemo, useState, type FormEvent, type ReactNode } from "react";
import { Download, LogOut, Plus, Upload } from "lucide-react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from "recharts";
import { api, type BudgetInput, type RecurringInput, type TransactionInput } from "./api/client";
import type { AuthUser, Budget, Dashboard, RecurringExpense, TransactionType } from "./types/domain";

const colors = ["#0f766e", "#2563eb", "#dc2626", "#9333ea", "#ea580c", "#16a34a", "#4f46e5"];

function currentMonth() {
  return new Date().toISOString().slice(0, 7);
}

function money(value: number) {
  return new Intl.NumberFormat("en-US", { style: "currency", currency: "USD" }).format(value);
}

export default function App() {
  const [user, setUser] = useState<AuthUser | null>(() => {
    const raw = localStorage.getItem("finance_user");
    return raw ? JSON.parse(raw) : null;
  });
  const [month, setMonth] = useState(currentMonth());
  const [dashboard, setDashboard] = useState<Dashboard | null>(null);
  const [budgets, setBudgets] = useState<Budget[]>([]);
  const [recurring, setRecurring] = useState<RecurringExpense[]>([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function refresh() {
    if (!api.token) return;
    setLoading(true);
    setError("");
    try {
      const [dashboardData, budgetData, recurringData] = await Promise.all([
        api.dashboard(month),
        api.budgets(month),
        api.recurringExpenses()
      ]);
      setDashboard(dashboardData);
      setBudgets(budgetData);
      setRecurring(recurringData);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Something went wrong");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    refresh();
  }, [month, user]);

  if (!user) {
    return <AuthScreen onAuthenticated={setUser} />;
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div>
          <p className="eyebrow">BudgetBook</p>
          <h1>BudgetBook</h1>
        </div>
        <div className="user-box">
          <span>{user.name}</span>
          <small>{user.email}</small>
        </div>
        <button
          className="ghost-button"
          onClick={() => {
            api.clearToken();
            setUser(null);
          }}
        >
          <LogOut size={18} /> Sign out
        </button>
      </aside>

      <main className="content">
        <header className="topbar">
          <div>
            <p className="eyebrow">Dashboard</p>
            <h2>{month}</h2>
          </div>
          <div className="toolbar">
            <input type="month" value={month} onChange={(event) => setMonth(event.target.value)} />
            <button onClick={() => api.downloadReport(month)}>
              <Download size={18} /> PDF
            </button>
          </div>
        </header>

        {error && <div className="alert">{error}</div>}
        {loading && <div className="subtle">Loading your numbers...</div>}

        {dashboard && (
          <>
            <section className="metric-grid">
              <Metric label="Income" value={money(dashboard.income)} tone="positive" />
              <Metric label="Expenses" value={money(dashboard.expenses)} tone="negative" />
              <Metric label="Net cashflow" value={money(dashboard.net)} tone={dashboard.net >= 0 ? "positive" : "negative"} />
            </section>

            <section className="dashboard-grid">
              <Panel title="Cashflow">
                <ResponsiveContainer width="100%" height={260}>
                  <AreaChart data={dashboard.dailyCashflow}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="date" />
                    <YAxis />
                    <Tooltip formatter={(value) => money(Number(value))} />
                    <Legend />
                    <Area dataKey="income" stroke="#0f766e" fill="#99f6e4" />
                    <Area dataKey="expenses" stroke="#dc2626" fill="#fecaca" />
                  </AreaChart>
                </ResponsiveContainer>
              </Panel>

              <Panel title="Category Spend">
                <ResponsiveContainer width="100%" height={260}>
                  <PieChart>
                    <Pie data={dashboard.categorySpend} dataKey="amount" nameKey="category" innerRadius={55} outerRadius={90}>
                      {dashboard.categorySpend.map((_, index) => (
                        <Cell key={index} fill={colors[index % colors.length]} />
                      ))}
                    </Pie>
                    <Tooltip formatter={(value) => money(Number(value))} />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </Panel>

              <Panel title="Budget Progress">
                <div className="stack">
                  {dashboard.budgets.length === 0 && <p className="subtle">No budgets for this month yet.</p>}
                  {dashboard.budgets.map((budget) => (
                    <div className="budget-row" key={budget.category}>
                      <div>
                        <strong>{budget.category}</strong>
                        <span>{money(budget.spent)} of {money(budget.limitAmount)}</span>
                      </div>
                      <progress max={100} value={Math.min(100, budget.percentUsed)} />
                    </div>
                  ))}
                </div>
              </Panel>

              <Panel title="Tags">
                <ResponsiveContainer width="100%" height={260}>
                  <BarChart data={dashboard.tagSummary}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="tag" />
                    <YAxis />
                    <Tooltip formatter={(value) => money(Number(value))} />
                    <Bar dataKey="amount" fill="#2563eb" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </Panel>
            </section>

            <section className="workspace-grid">
              <TransactionForm onSaved={refresh} />
              <BudgetForm month={month} budgets={budgets} onSaved={refresh} />
              <RecurringForm recurring={recurring} onSaved={refresh} />
              <ImportBox onImported={refresh} />
            </section>

            <Panel title="Recent Transactions">
              <table>
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Merchant</th>
                    <th>Category</th>
                    <th>Tag</th>
                    <th>Amount</th>
                  </tr>
                </thead>
                <tbody>
                  {dashboard.recentTransactions.map((transaction) => (
                    <tr key={transaction.id}>
                      <td>{transaction.date}</td>
                      <td>{transaction.merchant}</td>
                      <td>{transaction.category}</td>
                      <td><span className="pill">{transaction.tag}</span></td>
                      <td className={transaction.type === "INCOME" ? "positive" : "negative"}>{money(transaction.amount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Panel>
          </>
        )}
      </main>
    </div>
  );
}

function AuthScreen({ onAuthenticated }: { onAuthenticated: (user: AuthUser) => void }) {
  const [mode, setMode] = useState<"login" | "register">("register");
  const [name, setName] = useState("Demo User");
  const [email, setEmail] = useState("demo@example.com");
  const [password, setPassword] = useState("password123");
  const [error, setError] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    try {
      const response = mode === "register"
        ? await api.register(name, email, password)
        : await api.login(email, password);
      onAuthenticated(response.user);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not authenticate");
    }
  }

  return (
    <main className="auth-layout">
      <section className="auth-copy">
        <p className="eyebrow">BudgetBook</p>
        <h1>Track spending, budgets, imports, and monthly reports.</h1>
      </section>
      <form className="auth-card" onSubmit={submit}>
        <div className="segmented">
          <button type="button" className={mode === "register" ? "active" : ""} onClick={() => setMode("register")}>Register</button>
          <button type="button" className={mode === "login" ? "active" : ""} onClick={() => setMode("login")}>Login</button>
        </div>
        {mode === "register" && <label>Name<input value={name} onChange={(event) => setName(event.target.value)} /></label>}
        <label>Email<input value={email} onChange={(event) => setEmail(event.target.value)} /></label>
        <label>Password<input type="password" value={password} onChange={(event) => setPassword(event.target.value)} /></label>
        {error && <div className="alert">{error}</div>}
        <button type="submit">{mode === "register" ? "Create account" : "Sign in"}</button>
      </form>
    </main>
  );
}

function Metric({ label, value, tone }: { label: string; value: string; tone: "positive" | "negative" }) {
  return <div className="metric"><span>{label}</span><strong className={tone}>{value}</strong></div>;
}

function Panel({ title, children }: { title: string; children: ReactNode }) {
  return <section className="panel"><h3>{title}</h3>{children}</section>;
}

function TransactionForm({ onSaved }: { onSaved: () => void }) {
  const [input, setInput] = useState<TransactionInput>({
    type: "EXPENSE",
    amount: 45,
    date: new Date().toISOString().slice(0, 10),
    merchant: "Whole Foods",
    description: "Groceries",
    category: "Groceries",
    tag: "card"
  });
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setMessage("");
    try {
      await api.createTransaction(input);
      await onSaved();
      setMessage("Transaction saved");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save transaction");
    }
  }

  return (
    <Panel title="Add Transaction">
      <form className="compact-form" onSubmit={submit}>
        <select value={input.type} onChange={(event) => setInput({ ...input, type: event.target.value as TransactionType })}>
          <option value="EXPENSE">Expense</option>
          <option value="INCOME">Income</option>
        </select>
        <input type="number" step="0.01" value={input.amount} onChange={(event) => setInput({ ...input, amount: Number(event.target.value) })} />
        <input type="date" value={input.date} onChange={(event) => setInput({ ...input, date: event.target.value })} />
        <input value={input.merchant} onChange={(event) => setInput({ ...input, merchant: event.target.value })} />
        <input value={input.description} onChange={(event) => setInput({ ...input, description: event.target.value })} />
        <input value={input.category} onChange={(event) => setInput({ ...input, category: event.target.value })} />
        <input value={input.tag} onChange={(event) => setInput({ ...input, tag: event.target.value })} />
        <button type="submit"><Plus size={18} /> Add</button>
      </form>
      {error && <div className="alert">{error}</div>}
      {message && <p className="subtle">{message}</p>}
    </Panel>
  );
}

function BudgetForm({ month, budgets, onSaved }: { month: string; budgets: Budget[]; onSaved: () => void }) {
  const [input, setInput] = useState<BudgetInput>({ category: "Groceries", month, limitAmount: 500 });
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  useEffect(() => setInput((current) => ({ ...current, month })), [month]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setMessage("");
    try {
      const existingBudget = budgets.find(
        (budget) => budget.category.toLowerCase() === input.category.trim().toLowerCase() && budget.month === input.month
      );
      if (existingBudget) {
        await api.updateBudget(existingBudget.id, input);
      } else {
        await api.createBudget(input);
      }
      await onSaved();
      setMessage(existingBudget ? "Budget updated" : "Budget saved");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save budget");
    }
  }

  return (
    <Panel title="Budgets">
      <form className="compact-form" onSubmit={submit}>
        <input value={input.category} onChange={(event) => setInput({ ...input, category: event.target.value })} />
        <input type="number" step="0.01" value={input.limitAmount} onChange={(event) => setInput({ ...input, limitAmount: Number(event.target.value) })} />
        <button type="submit"><Plus size={18} /> Save</button>
      </form>
      {error && <div className="alert">{error}</div>}
      {message && <p className="subtle">{message}</p>}
      <div className="mini-list">{budgets.map((budget) => <span key={budget.id}>{budget.category}: {money(budget.limitAmount)}</span>)}</div>
    </Panel>
  );
}

function RecurringForm({ recurring, onSaved }: { recurring: RecurringExpense[]; onSaved: () => void }) {
  const [input, setInput] = useState<RecurringInput>({
    name: "Spotify",
    amount: 11.99,
    category: "Subscriptions",
    frequency: "MONTHLY",
    nextDueDate: new Date().toISOString().slice(0, 10),
    active: true
  });
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError("");
    setMessage("");
    try {
      await api.createRecurringExpense(input);
      await onSaved();
      setMessage("Recurring expense saved");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save recurring expense");
    }
  }

  return (
    <Panel title="Recurring">
      <form className="compact-form" onSubmit={submit}>
        <input value={input.name} onChange={(event) => setInput({ ...input, name: event.target.value })} />
        <input type="number" step="0.01" value={input.amount} onChange={(event) => setInput({ ...input, amount: Number(event.target.value) })} />
        <input value={input.category} onChange={(event) => setInput({ ...input, category: event.target.value })} />
        <select value={input.frequency} onChange={(event) => setInput({ ...input, frequency: event.target.value as RecurringInput["frequency"] })}>
          <option value="WEEKLY">Weekly</option>
          <option value="MONTHLY">Monthly</option>
          <option value="YEARLY">Yearly</option>
        </select>
        <input type="date" value={input.nextDueDate} onChange={(event) => setInput({ ...input, nextDueDate: event.target.value })} />
        <button type="submit"><Plus size={18} /> Add</button>
      </form>
      {error && <div className="alert">{error}</div>}
      {message && <p className="subtle">{message}</p>}
      <div className="mini-list">{recurring.slice(0, 4).map((item) => <span key={item.id}>{item.name}: {money(item.amount)}</span>)}</div>
    </Panel>
  );
}

function ImportBox({ onImported }: { onImported: () => void }) {
  const [message, setMessage] = useState("");
  const sample = useMemo(() => "date,merchant,description,amount,category,tag\n2026-05-01,Payroll,Salary,3200,Income,direct-deposit\n2026-05-04,Whole Foods,Groceries,-82.40,Groceries,card", []);

  return (
    <Panel title="CSV Import">
      <label className="file-button">
        <Upload size={18} /> Upload CSV
        <input type="file" accept=".csv" onChange={async (event) => {
          const file = event.target.files?.[0];
          if (!file) return;
          const result = await api.importTransactions(file);
          setMessage(`Imported ${result.imported} transactions`);
          onImported();
        }} />
      </label>
      <pre>{sample}</pre>
      {message && <p className="subtle">{message}</p>}
    </Panel>
  );
}
