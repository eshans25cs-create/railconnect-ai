# RAILCONNECT AI

**Your Journey. Your Intelligence. Your Safety.**

Intelligent Railway Booking, AI Travel Recommendation, Immersive Coach Simulation & Passenger Safety Platform for India (Indian Railways).

> **Strict Architecture Constraint**: 100% Pure Java backend & UI (`Spring Boot 3.4` + `Vaadin Flow 24` + Pure CSS). Zero custom JavaScript or TypeScript application files.

---

## Implemented Modules (Phases 1–10)
1. **Authentication & Security**: Registration with BCrypt + 6-digit hashed Email OTP (`/register`, `/verify-otp`), Login (`/login`), OTP-verified Password Reset (`/forgot-password`), Google OAuth 2.0 provisioning, and Spring Security RBAC.
2. **Passenger Dashboard**: Welcome overview, quick-action cards, live demo train search (`/dashboard`).
3. **AI Smart Train Recommendation & Assistant**: Compares Fastest, Cheapest, Best Overall, Earliest Arrival, and Most Suitable trains with hard arrival-deadline enforcement (`/trains`) plus an AI Railway Assistant (`/assistant`).
4. **Live Seat Availability & AI Berth Selection**: Supported-class validation, LHB & Vande Bharat berth maps (Green/Red/Blue/Grey), and 3-tier AI berth recommendations (`/availability`).
5. **Immersive Coach Experience (Pure Java/CSS)**: Coach exterior view, bay-by-bay panoramic walkthrough, zoom controls, ambient soundscape selector, and window/aisle indicators (`/coach-experience`).
6. **Passenger-Approved Booking & UPI Sandbox**: Fare breakdown preview, idempotent passenger approval, UPI intent sandbox, HMAC-SHA256 webhook verification, `DEMOPNR` issuance, and downloadable tickets (`/book`, `/bookings`).
7. **Live Train Tracking**: Pure-Java SVG India Corridor Radar Map with station nodes (`PASSED` / `CURRENT` / `UPCOMING`) and journey progress (`/tracking`).
8. **Ticket Cancellation & Sandbox Refunds**: Demo cancellation charge preview, cancellation confirmation, sandbox refund processing, and in-app notifications (`/bookings`).
9. **Passenger Safety & Reporting**: Lost luggage reporting with photo/PDF upload (`/luggage-report`), confidential theft/misbehaviour reporting with SOS helplines `139` / `182` / `112` (`/incident-report`).
10. **Role-Based Admin & Security Command**: Separated dashboards for `SUPER_ADMIN`, `SECURITY_OFFICER`, `LUGGAGE_SUPPORT`, and `BOOKING_SUPPORT` with audit logging (`/admin`).

---

## Seeded Demo Accounts (`demo` profile)
| Role | Email | Password |
|---|---|---|
| Passenger | `passenger@railconnect.demo` | `DemoPass@123` |
| Super Admin | `admin@railconnect.demo` | `DemoAdmin@123` |
| Security Officer | `security@railconnect.demo` | `DemoSec@123` |
| Luggage Support | `luggage@railconnect.demo` | `DemoLug@123` |
| Booking Support | `booking@railconnect.demo` | `DemoBook@123` |

---

## How to Run

### 1. Run Full Test Suite (20 JUnit 5 & MockMvc Tests)
```powershell
$env:MAVEN_USER_HOME = "C:\Users\Public\.m2"
.\mvnw.cmd test
```

### 2. Run Locally with MySQL 8
Ensure MySQL 8 is running on `localhost:3306` (configured via `.env` or environment variables `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`):
```powershell
$env:MAVEN_USER_HOME = "C:\Users\Public\.m2"
.\mvnw.cmd spring-boot:run
```

### 3. Run Locally with In-Memory H2 Fallback (No MySQL Setup Needed)
```powershell
$env:MAVEN_USER_HOME = "C:\Users\Public\.m2"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo,local-h2"
```

### 4. Run with Docker Compose (App + MySQL 8.4)
```powershell
docker compose up --build
```

---

## Documentation
- [Database & ER Diagram](docs/DATABASE_AND_ER.md)
- [REST API & Mode B Production Integration](docs/API_AND_INTEGRATION.md)
- Swagger UI (when running): `http://localhost:8080/swagger-ui.html`
