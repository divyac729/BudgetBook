import type { AuthResponse, Budget, Dashboard, RecurringExpense, Transaction, TransactionType, Frequency } from "../types/domain";

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080/api";

export interface TransactionInput {
  type: TransactionType;
  amount: number;
  date: string;
  merchant: string;
  description: string;
  category: string;
  tag: string;
}

export interface BudgetInput {
  category: string;
  month: string;
  limitAmount: number;
}

export interface RecurringInput {
  name: string;
  amount: number;
  category: string;
  frequency: Frequency;
  nextDueDate: string;
  active: boolean;
}

class ApiClient {
  token = localStorage.getItem("finance_token") ?? "";

  setToken(token: string) {
    this.token = token;
    localStorage.setItem("finance_token", token);
  }

  clearToken() {
    this.token = "";
    localStorage.removeItem("finance_token");
    localStorage.removeItem("finance_user");
  }

  async register(name: string, email: string, password: string) {
    const response = await this.request<AuthResponse>("/auth/register", {
      method: "POST",
      body: JSON.stringify({ name, email, password })
    });
    this.persistAuth(response);
    return response;
  }

  async login(email: string, password: string) {
    const response = await this.request<AuthResponse>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password })
    });
    this.persistAuth(response);
    return response;
  }

  dashboard(month: string) {
    return this.request<Dashboard>(`/analytics/dashboard?month=${month}`);
  }

  transactions() {
    return this.request<Transaction[]>("/transactions");
  }

  createTransaction(input: TransactionInput) {
    return this.request<Transaction>("/transactions", {
      method: "POST",
      body: JSON.stringify(input)
    });
  }

  budgets(month: string) {
    return this.request<Budget[]>(`/budgets?month=${month}`);
  }

  createBudget(input: BudgetInput) {
    return this.request<Budget>("/budgets", {
      method: "POST",
      body: JSON.stringify(input)
    });
  }

  updateBudget(id: number, input: BudgetInput) {
    return this.request<Budget>(`/budgets/${id}`, {
      method: "PUT",
      body: JSON.stringify(input)
    });
  }

  recurringExpenses() {
    return this.request<RecurringExpense[]>("/recurring-expenses");
  }

  createRecurringExpense(input: RecurringInput) {
    return this.request<RecurringExpense>("/recurring-expenses", {
      method: "POST",
      body: JSON.stringify(input)
    });
  }

  async importTransactions(file: File) {
    const body = new FormData();
    body.append("file", file);
    const response = await fetch(`${API_URL}/imports/transactions`, {
      method: "POST",
      headers: this.authHeaders(),
      body
    });
    if (!response.ok) throw new Error(await response.text());
    return response.json() as Promise<{ imported: number }>;
  }

  async downloadReport(month: string) {
    const response = await fetch(`${API_URL}/reports/monthly.pdf?month=${month}`, {
      headers: this.authHeaders()
    });
    if (!response.ok) throw new Error(await response.text());
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = `finance-report-${month}.pdf`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  private persistAuth(response: AuthResponse) {
    this.setToken(response.token);
    localStorage.setItem("finance_user", JSON.stringify(response.user));
  }

  private async request<T>(path: string, init: RequestInit = {}) {
    const response = await fetch(`${API_URL}${path}`, {
      ...init,
      headers: {
        "Content-Type": "application/json",
        ...this.authHeaders()
      }
    });
    if (!response.ok) {
      throw new Error(await response.text());
    }
    return response.json() as Promise<T>;
  }

  private authHeaders(): HeadersInit {
    return this.token ? { Authorization: `Bearer ${this.token}` } : {};
  }
}

export const api = new ApiClient();
