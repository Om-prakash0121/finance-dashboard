# Finance Dashboard — Backend API

A production-style Spring Boot backend for a role-based finance dashboard system. Built as an assessment submission, it demonstrates clean architecture, JWT authentication, role-based access control, financial record management, and aggregated analytics APIs.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.2 (Java 17) |
| Security | Spring Security + JWT (jjwt 0.11.5) |
| Persistence | Spring Data JPA + H2 (in-memory) |
| Validation | Jakarta Bean Validation |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Build | Maven |
| Tests | JUnit 5 + Mockito + MockMvc |

> **Database choice:** H2 in-memory was chosen deliberately for zero-config startup. Switching to PostgreSQL or MySQL requires only changing 3 lines in `application.properties` and adding the driver dependency — all JPA queries are database-agnostic.

---

## Getting Started

### Prerequisites
- Java 17+
- Maven 3.8+

### Run the application

```bash
cd finance-dashboard
mvn spring-boot:run
```

The server starts on **http://localhost:8080**

### Run the tests

```bash
mvn test
```

---

## Pre-seeded Accounts

The application seeds 3 ready-to-use accounts and 15 sample financial records on startup:

| Email | Password | Role |
|---|---|---|
| admin@finance.com | password123 | ADMIN |
| analyst@finance.com | password123 | ANALYST |
| viewer@finance.com | password123 | VIEWER |

---

## API Documentation

Swagger UI is available at:
**http://localhost:8080/swagger-ui.html**

H2 Console (for inspecting the database):
**http://localhost:8080/h2-console**
- JDBC URL: `jdbc:h2:mem:financedb`
- Username: `sa`, Password: *(empty)*

---

## Role-Based Access Control

| Endpoint | VIEWER | ANALYST | ADMIN |
|---|:---:|:---:|:---:|
| `POST /api/auth/login` | ✅ | ✅ | ✅ |
| `GET /api/records` | ✅ | ✅ | ✅ |
| `GET /api/records/{id}` | ✅ | ✅ | ✅ |
| `POST /api/records` | ❌ | ❌ | ✅ |
| `PUT /api/records/{id}` | ❌ | ❌ | ✅ |
| `DELETE /api/records/{id}` | ❌ | ❌ | ✅ |
| `GET /api/dashboard/summary` | ❌ | ✅ | ✅ |
| `GET /api/users` | ❌ | ❌ | ✅ |
| `POST /api/users` | ❌ | ❌ | ✅ |
| `PUT /api/users/{id}` | ❌ | ❌ | ✅ |
| `DELETE /api/users/{id}` | ❌ | ❌ | ✅ |
| `GET /api/users/me` | ✅ | ✅ | ✅ |

Access control is enforced at the method level using `@PreAuthorize` annotations backed by Spring Security — not just at the route level.

---

## API Reference

### Authentication

#### `POST /api/auth/login`
```json
{
  "email": "admin@finance.com",
  "password": "password123"
}
```
**Response:** JWT token + user info. Use the token as `Authorization: Bearer <token>` on all subsequent requests.

---

### Financial Records

#### `GET /api/records`
List records with optional filters and pagination.

| Query Param | Type | Description |
|---|---|---|
| `type` | `INCOME` \| `EXPENSE` | Filter by transaction type |
| `category` | string | Partial match, case-insensitive |
| `from` | `yyyy-MM-dd` | Start date (inclusive) |
| `to` | `yyyy-MM-dd` | End date (inclusive) |
| `page` | int (default 0) | Page number |
| `size` | int (default 10, max 100) | Page size |
| `sortBy` | string (default `date`) | Sort field |
| `sortDir` | `asc` \| `desc` | Sort direction |

#### `POST /api/records`
```json
{
  "amount": 5000.00,
  "type": "INCOME",
  "category": "Salary",
  "date": "2024-01-15",
  "notes": "January salary"
}
```

#### `PUT /api/records/{id}` — same body as POST
#### `DELETE /api/records/{id}` — soft delete (record is hidden, not removed)

---

### Dashboard Summary

#### `GET /api/dashboard/summary`
Returns aggregated analytics in a single call:
```json
{
  "totalIncome": 21700.00,
  "totalExpenses": 2379.00,
  "netBalance": 19321.00,
  "incomeByCategory": { "Salary": 20000.00, "Freelance": 1700.00 },
  "expenseByCategory": { "Groceries": 800.00, "Rent": 800.00 },
  "recentActivity": [ ... ],
  "monthlyTrends": [
    { "year": 2024, "month": 1, "income": 5000.00, "expenses": 120.00, "net": 4880.00 }
  ]
}
```

---

### User Management (ADMIN only)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/users` | List all users |
| `POST` | `/api/users` | Create a new user |
| `GET` | `/api/users/{id}` | Get user by ID |
| `PUT` | `/api/users/{id}` | Update name / role / status |
| `DELETE` | `/api/users/{id}` | Delete user (cannot delete self) |
| `GET` | `/api/users/me` | Current user profile |

---

## Project Structure

```
src/main/java/com/finance/dashboard/
├── config/           # Security, OpenAPI, DataSeeder
├── controller/       # REST controllers (Auth, User, Record, Dashboard)
├── dto/
│   ├── request/      # Validated inbound DTOs
│   └── response/     # Outbound response shapes
├── entity/           # JPA entities (User, FinancialRecord)
├── enums/            # Role, TransactionType, UserStatus
├── exception/        # Custom exceptions + GlobalExceptionHandler
├── repository/       # Spring Data JPA repositories
├── security/         # JWT provider, filter, UserPrincipal, UserDetailsService
└── service/
    ├── AuthService / UserService / FinancialRecordService / DashboardService
    └── impl/         # Concrete implementations
```

---

## Design Decisions & Tradeoffs

### Soft Delete
Financial records are never physically deleted — a `deleted` boolean flag is set instead. This preserves audit history and prevents accidental data loss, which is critical in financial systems.

### In-Memory H2 Database
Chosen for zero-setup convenience during assessment. Data resets on each restart. To persist data, replace with:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/financedb
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
```

### JWT Stateless Auth
No sessions are stored server-side. Tokens are self-contained and validated on every request via the `JwtAuthenticationFilter`. Token expiry is set to 24 hours.

### Role Hierarchy
Roles are not hierarchical in the DB (no inheritance) — each role grants explicit permissions. This makes the access model easier to reason about and audit.

### Pagination Cap
Record listing is capped at 100 per page (`Math.min(size, 100)`) to prevent accidental large data dumps.

### Single-endpoint Dashboard
All analytics (totals, category breakdown, trends, recent activity) are returned in one `GET /api/dashboard/summary` call to minimize round trips for the frontend.

---

## Optional Enhancements Implemented

- ✅ JWT authentication
- ✅ Pagination for record listing
- ✅ Search / filter support (type, category, date range)
- ✅ Soft delete
- ✅ Unit tests (Mockito)
- ✅ Integration tests (MockMvc)
- ✅ API documentation (Swagger UI)
