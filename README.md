# Finance Dashboard Backend

## Overview

This project is a backend system for managing financial transactions and generating analytics for a dashboard.

I built this to demonstrate backend architecture, role-based access control, and API design.

---

## Tech Stack

- Java (Spring Boot)
- MySQL
- Spring Security (JWT)
- JPA / Hibernate

---

### Role Descriptions

- **SUPER_ADMIN** — Full system ownership. Can assign any role including other SUPER_ADMINs. Maps to "Owner" in Razorpay.
- **ADMIN** — Administrative control over users and records. Cannot manage system-level configurations.
- **FINANCE_MANAGER** — Approves, rejects, or voids transactions. Sets financial priorities. Cannot manage users.
- **ANALYST** — Full read access for generating insights and reports. Cannot create or modify data.
- **ACCOUNTANT** — Creates and edits financial records. Cannot approve or manage users.
- **AUDITOR** — Compliance role. Immutable read-only access to all records and audit logs.
- **VIEWER** — Executive summary access only. Sees the dashboard but no raw records.

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.9+
- MySQL 8.x running locally 

### 1. Clone the Repository

```bash
git clone https://github.com/your-org/finance-dashboard.git
cd finance-dashboard
```

### 2. Set Up MySQL

```sql
-- Run in MySQL client (root user)
CREATE DATABASE finance_dashboard CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'financeuser'@'localhost' IDENTIFIED BY 'YourPassword123';
GRANT ALL PRIVILEGES ON finance_dashboard.* TO 'financeuser'@'localhost';
FLUSH PRIVILEGES;
```

### 3. Configure the Application

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/finance_dashboard?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=financeuser
spring.datasource.password=YourPassword123
app.jwt.secret=YourSuperSecretKeyAtLeast32CharactersLong
```

### 4. Build and Run

```bash
mvn clean install -DskipTests
mvn spring-boot:run
```

The application starts on **http://localhost:8080**

### 5. Swagger UI

Open your browser: **http://localhost:8080/swagger-ui.html**

---

## Default Seeded Users

On first startup, the `DataSeeder` creates these accounts:

| Email                       | Password     | Role              |
|-----------------------------|--------------|-------------------|
| superadmin@finance.com      | Admin@1234   | SUPER_ADMIN       |
| admin@finance.com           | Admin@1234   | ADMIN             |
| manager@finance.com         | Admin@1234   | FINANCE_MANAGER   |
| analyst@finance.com         | Admin@1234   | ANALYST           |
| accountant@finance.com      | Admin@1234   | ACCOUNTANT        |
| auditor@finance.com         | Admin@1234   | AUDITOR           |
| viewer@finance.com          | Admin@1234   | VIEWER            |

---

## Environment Configuration

| Property                        | Default                  | Description                        |
|---------------------------------|--------------------------|------------------------------------|
| `spring.datasource.url`         | —                        | MySQL JDBC URL                     |
| `spring.datasource.username`    | root                     | DB username                        |
| `spring.datasource.password`    | your_password            | DB password                        |
| `app.jwt.secret`                | —                        | HS256 signing key (min 32 chars)   |
| `app.jwt.expiration-ms`         | 86400000 (24h)           | JWT access token lifetime          |
| `app.jwt.refresh-expiration-ms` | 604800000 (7d)           | Reserved for future refresh tokens |
| `server.port`                   | 8080                     | HTTP port                          |

---

## API Reference

All responses follow the uniform envelope:

```json
{
  "success": true,
  "message": "optional message",
  "data": { ... },
  "timestamp": "2024-03-15T10:30:00"
}
```

Error responses include an `errorCode` field (e.g., `VALIDATION_ERROR`, `RESOURCE_NOT_FOUND`, `FORBIDDEN`).

---

### Authentication — `/api/auth`

#### POST `/api/auth/login`
Login and obtain a JWT Bearer token.

**Request:**
```json
{
  "email": "admin@finance.com",
  "password": "Admin@1234"
}
```

**Response (200):**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGc...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "userId": 1,
    "fullName": "Admin User",
    "email": "admin@finance.com",
    "role": "ADMIN"
  }
}
```

Use the token in subsequent requests:
```
Authorization: Bearer eyJhbGc...
```

#### GET `/api/auth/me`
Returns the currently authenticated user's info.  
**Requires:** Any valid token.

#### POST `/api/auth/change-password`
Change own password.  
**Requires:** Any valid token.

```json
{
  "currentPassword": "Admin@1234",
  "newPassword": "NewSecure@789"
}
```

---

### Users — `/api/users`
**Requires:** `ADMIN` or `SUPER_ADMIN`

#### POST `/api/users` — Create a user

```json
{
  "fullName": "Jane Smith",
  "email": "jane@finance.com",
  "password": "Secure@Pass1",
  "role": "ANALYST",
  "phone": "+919876543210",
  "department": "Analytics"
}
```

#### GET `/api/users` — List users (paginated + filterable)

Query parameters:
| Parameter | Type    | Description                        |
|-----------|---------|------------------------------------|
| `role`    | enum    | Filter by role                     |
| `active`  | boolean | Filter by status                   |
| `search`  | string  | Search by name or email            |
| `page`    | int     | Page number (0-indexed, default 0) |
| `size`    | int     | Page size (default 20)             |

#### GET `/api/users/{id}` — Get user by ID

#### PUT `/api/users/{id}` — Update user (partial, all fields optional)

```json
{
  "fullName": "Jane Updated",
  "role": "FINANCE_MANAGER",
  "active": true,
  "department": "Finance"
}
```

#### DELETE `/api/users/{id}` — Deactivate user (soft delete)

#### POST `/api/users/{id}/activate` — Reactivate a deactivated user

---

### Financial Records — `/api/records`

#### POST `/api/records` — Create a record
**Requires:** `ACCOUNTANT`, `FINANCE_MANAGER`, `ADMIN`, `SUPER_ADMIN`

```json
{
  "amount": 50000.00,
  "type": "EXPENSE",
  "category": "Technology",
  "transactionDate": "2024-03-15",
  "notes": "Annual AWS subscription",
  "tag": "TECH"
}
```

**Response includes:**
- `referenceNumber`: e.g., `TXN-2024-00000042`
- `status`: always `PENDING` on creation

#### GET `/api/records` — List records (paginated + filterable)
**Requires:** Any authenticated role

Query parameters:
| Parameter       | Type   | Description                                 |
|-----------------|--------|---------------------------------------------|
| `type`          | enum   | `INCOME` or `EXPENSE`                       |
| `category`      | string | Exact category match (case-insensitive)     |
| `status`        | enum   | `PENDING`, `APPROVED`, `REJECTED`, `VOIDED` |
| `fromDate`      | date   | Start date (YYYY-MM-DD)                     |
| `toDate`        | date   | End date (YYYY-MM-DD)                       |
| `search`        | string | Search in notes, reference, or tag          |
| `page`          | int    | Page number (default 0)                     |
| `size`          | int    | Page size (default 20)                      |
| `sortBy`        | string | Field to sort by (default `transactionDate`)|
| `sortDir`       | string | `asc` or `desc` (default `desc`)            |

#### GET `/api/records/{id}` — Get single record
**Requires:** Any authenticated role

#### PUT `/api/records/{id}` — Update record
**Requires:** `ACCOUNTANT`, `FINANCE_MANAGER`, `ADMIN`, `SUPER_ADMIN`  
**Business rule:** Only `PENDING` records can be edited.

#### DELETE `/api/records/{id}` — Soft-delete a record
**Requires:** `ADMIN`, `SUPER_ADMIN`  
**Business rule:** `APPROVED` records must be `VOIDED` first.

#### PATCH `/api/records/{id}/status` — Approve, Reject, or Void
**Requires:** `FINANCE_MANAGER`, `ADMIN`, `SUPER_ADMIN`

```json
{
  "status": "APPROVED",
  "remarks": "Verified against invoice #INV-2024-0042"
}
```

**Status transition rules:**

```
PENDING ──► APPROVED
PENDING ──► REJECTED
APPROVED ──► VOIDED
```

---

### Dashboard — `/api/dashboard`
**Requires:** Any authenticated role

#### GET `/api/dashboard/summary`

Query parameters:
| Parameter  | Type | Description                              |
|------------|------|------------------------------------------|
| `fromDate` | date | Start of range (optional, all-time if omitted) |
| `toDate`   | date | End of range (optional, defaults to today)     |

**Response:**
```json
{
  "success": true,
  "data": {
    "totalIncome": 347500.00,
    "totalExpenses": 320500.00,
    "netBalance": 27000.00,
    "totalRecords": 11,
    "pendingApprovals": 3,
    "totalActiveUsers": 7,
    "categoryBreakdown": [
      { "category": "Revenue", "type": "INCOME", "total": 335000.00 },
      { "category": "Salaries", "type": "EXPENSE", "total": 180000.00 }
    ],
    "monthlyTrend": [
      { "year": 2024, "period": 2, "type": "INCOME", "total": 250000.00 },
      { "year": 2024, "period": 2, "type": "EXPENSE", "total": 180000.00 }
    ],
    "weeklyTrend": [...],
    "recentActivity": [...]
  }
}
```

---

### Audit Logs — `/api/audit`

#### GET `/api/audit/records/{recordId}`
**Requires:** `ANALYST`, `FINANCE_MANAGER`, `ADMIN`, `SUPER_ADMIN`, `AUDITOR`

Returns all audit events for a specific financial record (creation, edits, status changes, deletions).

#### GET `/api/audit/users/{userId}`
**Requires:** `ADMIN`, `SUPER_ADMIN`, `AUDITOR`

Returns all actions performed by a specific user.

---

## Design Decisions and Assumptions

### 1. BigDecimal for All Financial Amounts
Float and Double introduce IEEE-754 rounding errors that are unacceptable in financial calculations (e.g., `0.1 + 0.2 ≠ 0.3`). All monetary values use `BigDecimal` with `precision=19, scale=4`, which supports values up to 999 trillion with 4 decimal places.

### 2. Soft Delete (Never Hard Delete)
Financial records and users are never permanently deleted. The `deleted=true` flag marks records as invisible to regular queries while preserving the complete audit trail. This is required by most financial regulations (e.g., GST, Companies Act).

### 3. Single-Role Model
Each user holds exactly one role. A multi-role model (join table) was considered but adds complexity without clear benefit for this use case. Role promotion is handled by updating the user's role field.

### 4. Transaction Status State Machine
Records follow a strict state machine:
```
PENDING → APPROVED  (by FINANCE_MANAGER+)
PENDING → REJECTED  (by FINANCE_MANAGER+)
APPROVED → VOIDED   (by FINANCE_MANAGER+)
```
These transitions are enforced in the service layer with explicit validation, not just at the DB constraint level.

### 5. Audit Logs Use REQUIRES_NEW Propagation
Audit log writes use `Propagation.REQUIRES_NEW` so they commit independently of the calling transaction. This means an audit entry is written even if the main operation fails partway through — critical for security monitoring.

### 6. Reference Number Generator
`TXN-YYYY-XXXXXXXX` format uses an `AtomicLong` counter seeded from the current timestamp. **Assumption:** Single JVM instance. For multi-node deployments, replace with a database sequence (`NEXTVAL`) or UUID.

### 7. DataSeeder is Profile-Gated
The `DataSeeder` only runs on `default` and `dev` profiles. In production, use Flyway or Liquibase migrations instead.

### 8. JWT Expiry
Access tokens expire in 24 hours (configurable). Refresh tokens are not implemented in this version — the client must re-authenticate after expiry. The infrastructure is in place (`refresh-expiration-ms` property) to add refresh tokens without breaking changes.

### 9. Password Policy
Passwords must be at least 8 characters and contain one uppercase, one lowercase, and one digit. This is enforced via Bean Validation on the DTO.

---

## Running Tests

### Unit Tests (no database needed)

```bash
mvn test
```

Tests use Mockito to mock all dependencies. No Spring context is loaded — they run fast.

### Integration Tests (H2 in-memory)

```bash
mvn verify -Dspring.profiles.active=test
```

Integration tests spin up the full Spring context with H2 and test the HTTP layer via MockMvc.

### Test Coverage Summary

| Test Class                      | What it covers                                               |
|---------------------------------|--------------------------------------------------------------|
| `AuthServiceTest`               | Login success/failure, password change validation            |
| `UserServiceTest`               | Create/update/deactivate users, duplicate email check        |
| `FinancialRecordServiceTest`    | Create, state machine transitions, soft delete rules         |
| `AuthIntegrationTest`           | Full HTTP login flow, 401 protection, validation errors      |

---

## Quick cURL Examples

```bash
# 1. Login
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"accountant@finance.com","password":"Admin@1234"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['accessToken'])")

# 2. Create a financial record
curl -X POST http://localhost:8080/api/records \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 12000.00,
    "type": "EXPENSE",
    "category": "Marketing",
    "transactionDate": "2024-03-15",
    "notes": "Google Ads Q1"
  }'

# 3. Get dashboard summary
curl http://localhost:8080/api/dashboard/summary \
  -H "Authorization: Bearer $TOKEN"

# 4. Approve a record (as Finance Manager)
MANAGER_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"manager@finance.com","password":"Admin@1234"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['accessToken'])")

curl -X PATCH http://localhost:8080/api/records/1/status \
  -H "Authorization: Bearer $MANAGER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status":"APPROVED","remarks":"Invoice verified"}'
```
