# RiverWatch Cebu — Increment 1: User Accounts and Authentication

Stack (per SRS): Spring Boot 3 (Java 17) · ReactJS (Vite) · PostgreSQL · JWT + RBAC.
Implements SRS FR-001 to FR-005 and NFR-S01, S03, S04, S05, S08.

## Run it

Needs: JDK 17+, Maven, Node 20+, PostgreSQL 16 (or Docker).

```bash
# 1. Database + backend
cd backend
cp .env.example .env            # edit DB_PASSWORD, JWT_SECRET (32+ chars), ADMIN_EMAIL, ADMIN_PASSWORD
docker compose up -d            # or use your own PostgreSQL and match DB_* in .env
mvn spring-boot:run             # Flyway creates the tables and the 5 sample barangays; API on :8080

# 2. Frontend (new terminal)
cd frontend
npm install
npm run dev                     # http://localhost:5173  (Vite proxies /api to :8080)
```

## Demo script (about 3 minutes)
1. Open `/register/resident`, submit empty form (field errors), then register a resident. Try the same email again (duplicate rejected).
2. Log in with a wrong password (error), then correctly → lands on the **Resident** dashboard. Menu: Dashboard, My profile.
3. Register a BDRRM officer at `/register/officer`, try to log in → "waiting for administrator approval" (status PENDING).
4. Log in as the admin from `.env` → **Admin** dashboard → *Officer approvals* → Approve.
5. Log in as the officer → **Officer** dashboard → *Residents* (only residents of the officer's own barangay).
6. While logged in as the resident, type `/app/admin` in the URL → redirected to the 403 page. `curl` the API with the resident token → HTTP 403.
7. Log out → the token stops working immediately (session is revoked in the database).
8. Enter 5 wrong passwords for one account → locked for 15 minutes.

## How the requirements are met
| Requirement | Where |
|---|---|
| FR-001 resident registration, validation, duplicate email blocked | `AuthService.register`, `RegisterRequest`, unique index on `lower(email)` |
| FR-002 officer registration with PENDING status | `AuthService.register(Role.OFFICER)` |
| FR-003 admin approves/rejects officers, audited | `AdminController`, `audit_log` |
| FR-004 login, time-limited token, logout | `AuthService.login/refresh/logout`; access token 30 min, refresh cookie 7 days (HttpOnly, rotated) |
| FR-005 RBAC, own-barangay scope, 403 otherwise | `SecurityConfig` URL rules + `DashboardController` barangay-scoped queries; frontend `RouteGuards.jsx` |
| NFR-S01 BCrypt cost 10 | `SecurityConfig.passwordEncoder` |
| NFR-S04 lock after 5 failures for 15 min | `AuthService.login` |
| NFR-S08 no secrets in repo | `.env` (git-ignored), `application.yml` reads environment |
| Roles | `RESIDENT`, `OFFICER`, `ADMIN` in `user_account.role` (CHECK constraint) |

Design notes: the access token is held only in browser memory; the refresh token is an HttpOnly, SameSite=Strict cookie stored hashed (SHA-256) in `user_session`. Logout revokes the session row, and every request checks that row, so a copied access token dies at logout. Unknown email and wrong password give the same message.

## Known limits
- Sample barangays and coordinates in `V1__auth_schema.sql` are placeholders until the pilot barangays are confirmed (SRS Appendix F).
- Password reset (FR-006, Should) and the household, alert and check-in features belong to later increments.
- No automated tests yet. Authorization test suite (NFR-S05) is the next addition.
## Increment 2: User Profile and Password Management

New in this increment (SRS FR-006, FR-011, NFR-S01, NFR-S03):

| Feature | Frontend | Backend endpoint |
|---|---|---|
| View and edit own profile (name, email, mobile) | `/app/profile` | `GET /api/v1/profile`, `PUT /api/v1/profile` |
| Change password (current password required) | `/app/change-password` | `POST /api/v1/auth/change-password` |
| Forgot password (email link) | `/forgot-password` | `POST /api/v1/auth/forgot-password` |
| Reset password with the emailed link | `/reset-password?token=...` | `GET /api/v1/auth/reset-password/validate`, `POST /api/v1/auth/reset-password` |

How it works
- **Profile:** the server edits only the account in the verified login token. No user id is accepted from the request, so one user cannot modify another user's profile. Email must stay unique.
- **Change password:** the current password is checked, the new one must be 8 to 72 characters, confirmed, and different from the old one. The new password is stored as a BCrypt hash and all other logins of that user are ended. The old password no longer works.
- **Forgot / reset password:** the system emails a link with a random 256-bit token. Only the SHA-256 hash of the token is stored (`password_reset_token`). The link expires after 30 minutes and works once; requesting a new link cancels older ones; a new request within 60 seconds is ignored. The response is the same whether or not the email exists. After a reset, all existing logins are ended and any lock on the account is cleared.
- Database: Flyway migration `V2__password_reset_and_rls.sql` adds `password_reset_token` and turns on row level security for all tables (this also blocks Supabase's public REST API).

### Email setup for password reset
Add to `backend/.env` (see `.env.example`):
```
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=<your gmail>
MAIL_PASSWORD=<Google App password>
MAIL_FROM=<your gmail>
APP_BASE_URL=http://localhost:5173
```
For a Gmail App password: Google Account → Security → 2-Step Verification → App passwords.
If `MAIL_HOST` is empty, the reset link is only printed in the backend console (development only).

### Demo script for Increment 2
1. Log in, open **My profile**, change the name and mobile number, save. Try an email that is already used (rejected) and an invalid mobile number.
2. Open **Change password**: wrong current password (error), mismatched confirmation (error), then a valid change. Log out and log in with the new password; the old one is rejected.
3. On the login page click **Forgot password?**, enter your email, open the emailed link, set a new password, and log in with it.
4. Open the same link again: it is rejected (single use). A link older than 30 minutes is rejected too.

## Increment 3: Rainfall alerts pipeline (Telegram)

Core Must Have features from the SRS, working from the database to the screen:

| Area | What it does | SRS |
|---|---|---|
| Rainfall thresholds | Officer adds, edits, deactivates and deletes thresholds (mm over a 1-72 h window, severity Advisory/Warning/Critical) for their own barangay. "Add suggested" creates 30/60/100 mm over 6 h. | FR-008 to FR-011 |
| Households | Resident registers one household (zone, address, members, contact), edits it and can switch alerts on or off. The officer verifies or rejects it; only verified households get alerts. | FR-013, FR-015, FR-016 |
| Telegram link | Resident presses "Link Telegram", opens the deep link, presses Start. The bot polls `/start CODE` (code valid 10 minutes, single use). | FR-014 |
| Flood zones | Officer adds, edits and deletes zones (name and risk level) that residents choose from. | FR-050 (partly) |
| Forecast check | Every 30 minutes (and on "Check now"), Open-Meteo hourly rain is fetched per barangay, stored as a snapshot and compared with the active thresholds from the current hour. | FR-019 to FR-021 |
| Alerts | An alert record stores the threshold, snapshot, severity, forecast total and time. Highest severity wins. No second alert within 3 hours unless it is more severe. A forecast older than 2 hours is marked stale. | FR-020, FR-022, FR-025, FR-027 |
| Delivery | One Telegram message per linked household. A failed send is retried after 1 minute, up to 3 attempts, then marked failed. The queue is in the database, so a restart loses nothing. | FR-023, FR-026 |
| History | Officer sees every alert with per-household delivery results. Residents see their barangay's alerts. | FR-054, FR-056, FR-057 |

### Telegram bot (free, 2 minutes)
1. In Telegram open **@BotFather**, send `/newbot`, choose a name and a username ending in `bot`.
2. Copy the token it gives you into `backend/.env` as `TELEGRAM_BOT_TOKEN=...` (never commit this file) and restart the backend.
3. Without a token the app still runs; residents just cannot link Telegram and no messages are sent.

### Try it
1. Sign in as the officer, open **Thresholds**, press "Add suggested thresholds".
2. Sign in as a resident, open **My household**, fill the form, press "Link Telegram" and press Start in Telegram. Then, as the officer, open **Households** and press **Verify**.
3. As the officer press **Check now** on the dashboard. To see an alert without real rain, add a threshold of `0.1` mm over `24` h; if any rain is forecast it fires. Check **Alerts** for the delivery result.

### Not in this increment
The personal evacuation check-in link inside the alert (part of FR-024), alert history search and export (FR-055, FR-058), the audit log viewer (FR-059), zone map positions (FR-050) and everything in Features 3.5 to 3.7 are planned for Increment 4.

### Tests
`mvn test` runs `AlertEvaluatorTest` (threshold comparison, highest severity, 3-hour cooldown, stale forecast).

## Backend tests

From the repository root, run the backend test suite with:

```bash
cd backend
mvn test
```

The test suite does not require a running PostgreSQL server or external API credentials.
