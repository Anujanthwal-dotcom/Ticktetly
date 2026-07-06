# Ticketly

A full-stack ticket booking web application — high-scale, cloud-native, OWASP-compliant.

## Overview

**Ticketly** is a ticket booking platform where users can browse shows, search via keyword or natural language AI, authenticate with Google/Facebook OAuth2, and book tickets with Stripe payments. PDF tickets are generated and stored in S3, and email confirmations are sent.

```text
User (Browser) ──▶ React SPA ──▶ REST API ──▶ PostgreSQL + Redis
                      │              │
                      │        ┌─────┴──────────────┐
                      │        │ Stripe │ Gemini AI  │
                      │        │ S3     │ Email SMTP │
                      └────────┴────────────────────┘
```

## Repo Structure

```
ticketmaster/
├── ticketly/              # Backend — Spring Boot 4 + Java 25
│   ├── src/main/java/     # Modular monolith (show, ticket, user, payment, ...)
│   ├── pom.xml            # Maven build
│   └── README.md          # Backend-specific docs
│
├── ticketly-frontend/     # Frontend — Vite + React 19 + TypeScript
│   ├── src/               # Pages, components, stores, API client
│   ├── package.json
│   └── PLAN.md
│
└── README.md              # ← You are here
```

## Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Java 25, TypeScript |
| **Backend** | Spring Boot 4.1, JPA, Spring Modulith |
| **Frontend** | React 19, Zustand, React Router 6 |
| **Styling** | TailwindCSS v4, Lucide React |
| **Database** | PostgreSQL (via Docker) |
| **Cache & Sessions** | Redis (via Docker) |
| **Object Storage** | AWS S3 / LocalStack (via Docker) |
| **Auth** | OAuth 2.0 (Google, Facebook), session-based |
| **Payments** | Stripe |
| **AI Search** | LangChain4j + Google Gemini |
| **Email** | SMTP (Jakarta Mail) |
| **Rate Limiting** | Bucket4j |
| **PDF** | Apache PDFBox |

## Backend Modules

The backend is a **modular monolith** with these packages:

| Module | Purpose |
|---|---|
| `show/` | Show CRUD, search (keyword + AI), JPA specifications |
| `ticket/` | Booking logic, PDF generation, seat management |
| `user/` | OAuth2 user creation/update, profile endpoint |
| `payment/` | Stripe integration, webhooks, payment verification |
| `notification/` | Email notifications via SMTP |
| `aisearch/` | Gemini-powered natural-language show search |
| `config/` | Security, Redis, Stripe, Async, Gemini config |
| `storage/` | S3 file upload/download |
| `exception/` | `@ControllerAdvice` exception handling |

## Frontend Pages

| Route | Page | Auth Required |
|---|---|---|
| `/` | Home (hero + upcoming shows) | No |
| `/shows/:id` | Show Detail + Booking | No (booking requires auth) |
| `/shows/past` | Past Shows | No |
| `/search` | Search (keyword / AI toggle) | No |
| `/tickets` | My Tickets | Yes |
| `/tickets/:id` | Ticket Detail + PDF download | Yes |
| `/shows/new` | Create Show | Yes |
| `/login` | Login (Google / Facebook) | No |

## Key Features

- **AI-Powered Search** — natural-language queries like *"jazz shows this weekend under $50"* parsed by Gemini into structured filters
- **Stripe Payments** — server-side price derivation, intent verification, double-use prevention at DB + service level, webhook handling
- **OWASP Compliance** — ownership checks, parameterized queries, HTTPS enforcement, rate limiting, session fixation protection, security headers
- **PDF Tickets** — auto-generated ticket PDFs uploaded to S3, downloadable from ticket detail page
- **Rate Limiting** — Bucket4j on search and payment endpoints (per-IP)
- **Redis Caching** — upcoming/past shows cached with eviction on create/delete

## Running Locally

### Prerequisites

- Docker & Docker Compose
- Java 25 (JDK)
- Node.js 20+
- A Stripe account (test mode)
- Google OAuth2 client ID + secret
- Facebook OAuth2 app ID + secret
- Google Gemini API key

### 1. Start infrastructure

```bash
docker compose up -d
```

This runs PostgreSQL (port 7001), Redis (6379), and LocalStack (4566).

### 2. Configure environment

```bash
cp ticketly/.env.example ticketly/.env
# Fill in: STRIPE_SECRET_KEY, STRIPE_WEBHOOK_SECRET,
#          GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET,
#          FACEBOOK_CLIENT_ID, FACEBOOK_CLIENT_SECRET,
#          GEMINI_API_KEY, MAIL_* (optional)
```

### 3. Start the backend

```bash
cd ticketly
./mvnw spring-boot:run
```

The API is available at `http://localhost:8080`.

### 4. Start the frontend

```bash
cd ticketly-frontend
npm install
npm run dev
```

The app is available at `http://localhost:3000`.

### 5. Auth & login flow

- Frontend links: `/oauth2/authorization/google` or `/oauth2/authorization/facebook`
- Backend redirects to `http://localhost:3000` after successful login
- Session stored in Redis (`JSESSIONID` cookie)

## Architecture Decisions

- **No role-based auth** — any authenticated user can create shows; ownership checked at service layer
- **DTOs only** — entities never serialized directly; all responses use `ShowResponse`, `TicketResponse`, `UserResponse`
- **LAZY fetching** — all `@ManyToOne` are `FetchType.LAZY` with `JOIN FETCH` in repository queries
- **`@Lazy` dependency** — `ShowService` ↔ `TicketService` circular dependency broken with `@Lazy`
- **Payment flow** — amount derived server-side from show price; frontend never sends price

## Booking Flow

1. User clicks "Book Ticket" on a show detail page
2. Frontend sends `showId` → `POST /api/payments/create-intent` (server derives amount from show price)
3. Stripe Elements confirms payment client-side
4. Frontend sends `paymentIntentId` + `showId` → `POST /api/tickets`
5. Backend verifies: payment status = `succeeded`, amount matches, `receiptEmail` matches user
6. Ticket created → PDF generated → uploaded to S3 → email sent
7. Webhook handles `payment_intent.payment_failed` and `charge.refunded`

## API Endpoints

### Public
- `GET /api/shows` — upcoming shows
- `GET /api/shows/past` — past shows
- `GET /api/shows/search?q=` — keyword search
- `GET /api/shows/ai-search?q=` — AI-powered search

### Authenticated
- `POST /api/shows` — create a show
- `DELETE /api/shows/{id}` — delete a show
- `GET /api/tickets` — my tickets
- `POST /api/tickets` — book a ticket
- `GET /api/tickets/{id}` — ticket details
- `GET /api/tickets/{id}/download` — download PDF
- `POST /api/payments/create-intent` — create Stripe PaymentIntent
- `GET /api/user/me` — current user profile

### Webhook (no auth)
- `POST /api/payments/webhook` — Stripe event webhook

## License

MIT
