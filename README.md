# BudgetBook

BudgetBook is a full-stack personal finance app for tracking spending, managing monthly budgets, importing CSV transactions, monitoring recurring expenses, reviewing category and tag analytics, and exporting monthly PDF reports. It is built with Spring Boot, PostgreSQL, JWT authentication, and React/TypeScript.

## Features

- JWT registration and login
- Transaction CRUD with merchant, category, and bank-style tags
- Budgets by category and month
- Recurring expenses
- Category analytics, cashflow charts, and tag summaries
- CSV transaction import
- Monthly PDF report export
- PostgreSQL Docker Compose setup
- GitHub Actions CI for backend and frontend

## Tech Stack

- Backend: Java 21, Spring Boot 3, Spring Security, Spring Data JPA, PostgreSQL
- Frontend: React 18, TypeScript, Vite, Recharts, lucide-react
- DevOps: Docker Compose, GitHub Actions

## Run Locally

Start PostgreSQL:

```bash
docker compose up -d
```

Run the backend:

```bash
cd backend
mvn spring-boot:run
```

Run the frontend:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

## CSV Import Format

Upload a `.csv` file with these columns:

```csv
date,merchant,description,amount,category,tag
2026-05-01,Payroll,Salary,3200,Income,direct-deposit
2026-05-04,Whole Foods,Groceries,-82.40,Groceries,card
```

Positive amounts import as income. Negative amounts import as expenses.

A ready-to-use example is available at `samples/transactions.csv`.

## API Overview

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/analytics/dashboard?month=YYYY-MM`
- `GET /api/transactions`
- `POST /api/transactions`
- `GET /api/budgets?month=YYYY-MM`
- `POST /api/budgets`
- `GET /api/recurring-expenses`
- `POST /api/recurring-expenses`
- `POST /api/imports/transactions`
- `GET /api/reports/monthly.pdf?month=YYYY-MM`

## Environment

Backend defaults are defined in `backend/src/main/resources/application.yml`.

```bash
DB_URL=jdbc:postgresql://localhost:5432/finance_tracker
DB_USERNAME=finance
DB_PASSWORD=finance
JWT_SECRET=replace-with-a-long-random-secret
JWT_EXPIRATION_MINUTES=1440
```
