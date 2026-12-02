# RAILCONNECT AI — MySQL 8 Database & ER Documentation

## Schema Overview
All tables are managed via **Flyway** migrations in `src/main/resources/db/migration/` with Hibernate `ddl-auto: validate`:
- `V1__init_core_schema.sql`: Users, profiles, roles, OTP verifications, OAuth accounts, sessions, stations, trains, routes, stops, coach layouts, coaches, seats, bookings, booking passengers, payments, notifications, audit logs, system settings.
- `V2__seed_demo_data.sql`: RBAC roles, demo Indian Railways stations, initial trains, coach layouts.
- `V3__seed_routes_and_ai_tables.sql`: `ai_recommendations`, `ai_conversation_logs`, additional corridor trains, `train_routes`, `train_stops`.
- `V4__availability_snapshots.sql`: `availability_snapshots`.
- `V5__booking_attempts_webhooks_and_tickets.sql`: `booking_attempts`, `payment_webhooks`, `tickets`, `cancellations`, `refunds`.
- `V6__safety_and_admin_tables.sql`: `lost_luggage_reports`, `incident_reports`, `evidence_files`, `complaint_assignments`, `complaint_updates`, `admin_actions`.

---

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned
    users ||--o| user_profiles : owns
    users ||--o{ otp_verifications : verifies
    users ||--o{ oauth_accounts : links
    users ||--o{ user_sessions : holds

    stations ||--o{ trains : origin_or_dest
    trains ||--|| train_routes : defines
    train_routes ||--o{ train_stops : includes
    trains ||--o{ coaches : has
    coach_layouts ||--o{ coaches : templates
    coaches ||--o{ seats : contains
    trains ||--o{ availability_snapshots : tracks

    users ||--o{ bookings : creates
    trains ||--o{ bookings : booked_on
    bookings ||--o{ booking_passengers : lists
    bookings ||--o{ booking_attempts : logs
    bookings ||--o{ payments : paid_via
    bookings ||--o| tickets : issues
    bookings ||--o| cancellations : cancelled_by
    cancellations ||--o| refunds : triggers

    users ||--o{ lost_luggage_reports : files
    users ||--o{ incident_reports : files
    users ||--o{ notifications : receives
    users ||--o{ audit_logs : audited
```

## Security & Precision Standards
- Passwords and 6-digit OTPs are stored exclusively as **BCrypt** hashes.
- Monetary values use `DECIMAL(10, 2)` / `DECIMAL(12, 2)`.
- Internal timestamps use UTC (`TIMESTAMP(6)`), while train schedules use `TIME` local station wall-clock time.
- Optimistic locking (`@Version`) is enabled on `users`, `bookings`, and `payments`.
- `idempotency_key` (`UNIQUE`) prevents duplicate booking creation; `event_id` (`UNIQUE`) prevents duplicate payment webhook processing.
