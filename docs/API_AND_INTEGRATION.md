# RAILCONNECT AI — REST API & Mode B Production Integration Guide

## Interactive OpenAPI / Swagger UI
When the application is running:
- **OpenAPI Spec**: `GET http://localhost:8080/v3/api-docs`
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **Health Check**: `GET http://localhost:8080/api/v1/health`

---

## Versioned Endpoints (`/api/v1`)

| Domain | Method & Path | Access |
|---|---|---|
| Auth | `POST /api/v1/auth/register`, `/verify-otp`, `/resend-otp`, `/forgot-password`, `/reset-password`, `/logout` | Public |
| Trains | `GET /api/v1/trains/search`, `/{trainId}`, `/{trainId}/route`, `/{trainId}/availability` | Public |
| Coaches | `GET /api/v1/coaches/{coachId}/layout`, `/{coachId}/media`, `/{coachId}/seats` | Public |
| AI | `POST /api/v1/ai/recommend-trains`, `/recommend-berths`, `/assistant` | Public |
| Tracking | `GET /api/v1/tracking/{trainNumber}` | Public |
| Bookings | `POST /api/v1/bookings/preview`, `/approve`, `GET /`, `GET /{id}`, `GET /{id}/ticket`, `GET /{id}/cancellation-preview`, `POST /{id}/cancel` | Authenticated (Owner/Admin) |
| Payments | `POST /api/v1/payments/initiate`, `/verify`, `GET /{id}` | Authenticated |
| Webhooks | `POST /api/v1/payments/webhook` | HMAC-SHA256 Signed (`X-RailConnect-Signature`) |
| Safety | `POST /api/v1/reports/luggage`, `GET /luggage`, `GET /luggage/{id}`, `POST /incidents`, `GET /incidents`, `GET /incidents/{id}`, `POST /{type}/{id}/evidence` | Authenticated (Owner/Staff) |
| Notifications | `GET /api/v1/notifications`, `POST /notifications/{id}/read` | Authenticated |
| Admin | `GET /api/v1/admin/overview`, `/bookings`, `/luggage`, `PATCH /luggage/{id}/status`, `GET /incidents`, `PATCH /incidents/{id}/status`, `GET /audit-logs` | Role-Gated (`@PreAuthorize`) |

---

## Mode B: Authorized Production Integration Roadmap

The current release operates in **Mode A (DEMO MODE)** with simulated schedules, simulated availability, and a UPI payment sandbox. To transition to **Mode B (PRODUCTION)**:

1. **Indian Railways / IRCTC / CRIS Integration**:
   - Implement `RailwayDataProvider` (`com.railconnectai.trains.RailwayDataProvider`) with an authorized CRIS/IRCTC B2B API client using mutual TLS / API keys.
   - Never scrape or automate unauthorized railway portals.
2. **Authorized UPI Payment Gateway**:
   - Replace `PaymentService.verifySandboxPayment` with your authorized gateway (e.g., Razorpay, Cashfree, PayU, or NPCI PSP) and configure `PAYMENT_SANDBOX_SECRET` with the live webhook signing secret.
3. **Google OAuth 2.0 & SMTP**:
   - Set `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`.
4. **S3-Compatible Evidence Storage**:
   - Point `EvidenceStorageService` to an encrypted S3/MinIO bucket with private ACLs and retention policies.
5. **Activate Production Profile**:
   - Set `SPRING_PROFILES_ACTIVE=production` and build with `.\mvnw.cmd clean package -Pproduction`.
