export type TransactionType = "INCOME" | "EXPENSE";
export type Frequency = "WEEKLY" | "MONTHLY" | "YEARLY";

export interface AuthUser {
  id: number;
  name: string;
  email: string;
}

export interface AuthResponse {
  token: string;
  user: AuthUser;
}

export interface Transaction {
  id: number;
  type: TransactionType;
  amount: number;
  date: string;
  merchant: string;
  description: string;
  category: string;
  categoryColor: string;
  tag: string;
}

export interface Budget {
  id: number;
  category: string;
  categoryColor: string;
  month: string;
  limitAmount: number;
}

export interface RecurringExpense {
  id: number;
  name: string;
  amount: number;
  category: string;
  categoryColor: string;
  frequency: Frequency;
  nextDueDate: string;
  active: boolean;
}

export interface Dashboard {
  income: number;
  expenses: number;
  net: number;
  categorySpend: Array<{ category: string; amount: number }>;
  budgets: Array<{ category: string; limitAmount: number; spent: number; percentUsed: number }>;
  tagSummary: Array<{ tag: string; amount: number }>;
  dailyCashflow: Array<{ date: string; income: number; expenses: number }>;
  recentTransactions: Array<{
    id: number;
    type: TransactionType;
    amount: number;
    date: string;
    merchant: string;
    category: string;
    tag: string;
  }>;
}
