# ERP SCM

A mini ERP supply-chain system: purchase requisitions, multi-level approval, PO
conversion, and goods receiving, built with Spring Boot (API), Next.js (web),
Flutter (mobile), and **PostgreSQL**. Full RBAC/audit scaffolding matches the
spec's broader module list (items, suppliers, warehouses, subinventories,
locators, etc. all exist as real tables), but the built-out business logic
focuses on one procurement flow end to end, done properly, rather than a
shallow pass across RFQs/quotations/invoicing/payment too (see
[What was scoped out](#what-was-scoped-out-and-why) below).

## Why this project

The interesting part of a receiving system is what happens when two people
scan in a delivery against the same PO line at the same time — or when a
warehouse app and a desktop app both try to post the last unit of an
over-ordered shipment. This project's core design decision lives in
[`ReceiptService.postLine`](backend/src/main/java/com/erpscm/service/ReceiptService.java):
posting a receipt is **not** "read the remaining balance, check it in Java,
then write" — that read-then-write gap is exactly where two concurrent
requests can both pass the check and together over-receive a line. Instead,
every receipt line goes through two atomic, database-enforced steps:

1. **The over-receipt guard** — a single guarded `UPDATE`:
   ```sql
   UPDATE purchase_order_lines
      SET received_quantity = received_quantity + :qty
    WHERE id = :lineId
      AND received_quantity + :qty <= ordered_quantity
   ```
   Postgres's row lock is what makes this safe under concurrency: the second
   of two racing transactions blocks on that row lock until the first
   commits, then re-evaluates the `WHERE` clause against the balance the
   first transaction just left behind — not against a stale value read
   earlier in Java. Whichever request would push `received_quantity` past
   `ordered_quantity` updates **zero rows**, and the service treats that as
   an `OverReceiptException` (HTTP 409). No row is ever corrupted into an
   invalid over-received state, and no lost update is possible.

2. **The atomic on-hand upsert** — `INSERT ... ON CONFLICT (item_id,
   subinventory_id, locator_id) DO UPDATE SET quantity = quantity +
   EXCLUDED.quantity`. Two concurrent receipts against the same item/location
   are both durably reflected, because there's no separate "read current
   quantity, add, write back" step in application code to race on — Postgres
   resolves the conflict and applies the increment as one indivisible
   statement.

Both steps happen inside the *same* transaction as writing the `receipt_lines`
row and the `inventory_transactions` audit row — so a receipt is posted
atomically (receiving record + inventory movement + on-hand balance, all
consistent) or not at all.

This is verified for real in
[`ReceiptOverReceiptConcurrencyTest`](backend/src/test/java/com/erpscm/service/ReceiptOverReceiptConcurrencyTest.java):
two threads race to post 6 units each against a PO line ordered for 10 (6 + 6
= 12 would over-receive it), both against the real `erp_scm_test` Postgres
database — not mocked — and the test asserts exactly one succeeds, the other
is rejected as an over-receipt, and the final on-hand balance reflects only
the winner (never 12, never a silently dropped 6).

## Architecture

```
erp-scm-system/
├── backend/    Spring Boot 4 (Java 22) REST API + Flyway + PostgreSQL
├── frontend/   Next.js 16 (App Router, TypeScript, Tailwind) web app
├── mobile/     Flutter (Riverpod) app — auth, approvals, receiving
└── docker-compose.yml
```

### Backend package layout (`backend/src/main/java/com/erpscm`)

```
config/         Spring Security, JPA auditing
security/       JWT issuing/parsing, UserDetailsService, auth filter
controller/     Thin REST controllers — no business logic
service/        PrService, PoService, ReceiptService (the state machines + the atomic receipt)
repository/     Spring Data JPA + the two guarded/atomic native queries
entity/         JPA entities (full schema — see below)
dto/            Request/response records
mapper/         Entity -> DTO mapping
validation/     Bean Validation + one custom class-level validator
exception/      Domain exceptions + a single @RestControllerAdvice
specification/  JPA Specifications for PR list filtering ("my approvals")
audit/          AuditService — writes a real audit_logs row in the SAME transaction as the change it records
notification/   Structured-log notification hook (see note below)
integration/    Seam for an external ERP/finance push (see note below)
reporting/      On-hand summary report
```

Request lifecycle: **Controller → DTO validation → Service → business rules →
Repository → PostgreSQL.** Controllers never touch entities or write business
logic directly.

### Schema

Every business table carries `id, created_at, created_by, updated_at,
updated_by, status, version` (the last two via Spring Data JPA auditing +
`@Version` for optimistic locking). The full entity model from the spec is
implemented as real Flyway-migrated tables — `users, roles, permissions,
user_roles, role_permissions, items, categories, uoms, suppliers,
supplier_sites, warehouses, subinventories, locators,
purchase_requisitions(_lines), purchase_orders(_lines), receipts(_lines),
inventory_transactions, onhand_quantities, audit_logs` — even though only the
PR → PO → Receipt slice has full service/controller logic built on top (see
migrations in [`backend/src/main/resources/db/migration`](backend/src/main/resources/db/migration)).

### RBAC

Real permission codes (`PR_CREATE`, `PR_APPROVE`, `PO_CREATE`, `PO_APPROVE`,
`RECEIPT_CREATE`, `INVENTORY_TRANSFER`, `ADMIN_USER_MANAGEMENT`, ...) are
checked with `@PreAuthorize("hasAuthority('...')")` at the **service layer**,
never `if (user.isAdmin())`. Approval is gated by both the `PR_APPROVE`
permission *and* the approver's personal `approval_limit` — a manager with
`PR_APPROVE` still can't approve a requisition above what they're personally
trusted for (`ApprovalLimitExceededException`, tested in
`PrApprovalFlowTest`).

## What was scoped out, and why

The spec's full flow is Requester → PR → Manager Approval → RFQ → Supplier
Quotations → Award → PO → Receipt → Inspection → Inventory → Supplier Invoice
→ Payment, across dozens of modules. Building all of that shallowly produces
exactly what a portfolio shouldn't have: untested surface area. This build
implements PR creation, approval (with amount-limit + RBAC enforcement), PR →
PO conversion, and PO receipt with the atomic on-hand update — fully, with
real concurrency and optimistic-locking tests against real Postgres — and
stops there. **RFQ, supplier quotations, award, supplier invoicing, and
payment are not implemented** as features (no service/controller/UI for
them), though the schema still tells the complete story via the full entity
model above. `notification/` and `integration/` are real, wired hook points
(a structured log line and an interface, respectively) rather than an actual
email/SMS provider or external ERP integration, since neither could be
meaningfully tested against real infrastructure in this build.

The mobile app is scoped to **authentication, approvals, and receiving** —
the two "in the field" workflows (approve on the go, receive at the dock).
Requisition creation is desk-bound and is fully implemented on the web app
instead; the mobile `purchasing/` feature folder is kept (to match the
feature-based `lib/features/*` layout) but only holds a placeholder screen
pointing at the web app.

## Running locally

### Docker Compose (Postgres + backend + frontend)

```bash
docker compose up --build
# backend:  http://localhost:8080
# frontend: http://localhost:3000
```

### Native (what this build was actually developed/tested against)

```bash
# 1. Postgres: create erp_scm / erp_scm_test databases + an erp_scm role (see backend/src/main/resources/application.yml for the exact env vars)

# 2. Backend
cd backend
./gradlew bootRun            # Flyway migrates + seeds RBAC/master data automatically

# 3. Web
cd frontend
npm install
npm run dev                  # http://localhost:3000, talks to the API at NEXT_PUBLIC_API_BASE_URL (default http://localhost:8080)

# 4. Mobile
cd mobile
flutter pub get
flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080   # 10.0.2.2 = Android emulator's host loopback
```

Seed users (password `Password123!` for all): `admin` (all permissions),
`rrequester` (PR_CREATE/PR_VIEW), `mmanager` (PR_APPROVE/PO_CREATE, approval
limit $5,000), `lowlimitmanager` (PR_APPROVE, approval limit $100 — for
exercising the approval-limit rejection), `wclerk` (RECEIPT_CREATE).

## Tests

Backend tests run against a **real PostgreSQL database** (`erp_scm_test`) —
not H2, not mocks — via `./gradlew test`. This is the same database Flyway
migrates for local dev, just a separate `_test` copy, so the atomic-update
and optimistic-locking guarantees are verified against actual Postgres
locking behavior, not simulated:

- `ReceiptOverReceiptConcurrencyTest` — the centerpiece: two real threads,
  two real transactions, one PO line, over-receipt is impossible.
- `OptimisticLockingTest` — two managers' sessions editing the same PR;
  the second commit gets a clean `ObjectOptimisticLockingFailureException`,
  never a silent overwrite.
- `PrApprovalFlowTest` — the DRAFT → PENDING_APPROVAL → APPROVED/REJECTED
  state machine, the approval-limit rejection, RBAC denial for a user without
  `PR_APPROVE` (rejected at the service layer via `@PreAuthorize`, not just
  hidden in a UI), and a real `audit_logs` row written for the approval with
  old/new values.

```bash
cd backend && ./gradlew test
```

A full curl-based end-to-end walkthrough (login → PR → submit → approve → PO
→ partial receipt → final receipt → PO auto-closes → over-receipt rejected →
RBAC denial rejected) lives in [`smoke_test.sh`](smoke_test.sh) — run it
against a locally running backend (`./gradlew bootRun`) with `bash
smoke_test.sh`.

Frontend: `cd frontend && npm run build && npm run lint`.
Mobile: `cd mobile && flutter analyze && flutter test` — widget tests use
`http`'s `MockClient` to fake the HTTP transport (never a real backend call),
so the *real* `ApiClient`/repository/JSON-parsing code is exercised, just
against a canned response instead of a live server.

## Tech stack

**Backend:** Java 22, Spring Boot 4, Spring Security + JWT (jjwt) + refresh
tokens, Spring Data JPA (Hibernate), Flyway, PostgreSQL, springdoc-openapi
(Swagger UI at `/swagger-ui.html`), Gradle.
**Web:** Next.js 16 (App Router), TypeScript, Tailwind CSS.
**Mobile:** Flutter, Riverpod, `http`.
**Infra:** Docker + docker-compose, GitHub Actions CI (Postgres service
container for the backend job).

## Project status

Portfolio/demo project. `JWT_SECRET` and database credentials in
`application.yml`/`docker-compose.yml` are dev-only placeholders and must be
replaced via environment variables for any real deployment.
