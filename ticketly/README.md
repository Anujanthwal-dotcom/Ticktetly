# Ticketly

A high-scale ticket booking web application built with Spring Boot, designed as a modular monolith.

```
┌─────────────────────────────────────────────────────────┐
│                        TICKETLY                         │
│               Ticket Booking Web Application             │
└─────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────┐
│                   MODULAR MONOLITH                       │
│                                                          │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌─────────┐ │
│  │  SHOW    │  │  TICKET  │  │   USER   │  │ PAYMENT │ │
│  │  Module  │  │  Module  │  │  Module  │  │ Module  │ │
│  └──────────┘  └──────────┘  └──────────┘  └─────────┘ │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐               │
│  │  NOTIF   │  │  CONFIG  │  │   AI     │               │
│  │  Module  │  │  Module  │  │  Search  │               │
│  └──────────┘  └──────────┘  └──────────┘               │
└─────────────────────────────────────────────────────────┘
```

## Tech Stack

```
┌──────────────────────────────────────────────────────────┐
│                    TECHNOLOGY STACK                       │
├────────────┬─────────────────────────────────────────────┤
│ Language   │ Java 25                                     │
│ Framework  │ Spring Boot 4.1.0                           │
│ Database   │ PostgreSQL                                  │
│ Cache      │ Redis                                       │
│ Storage    │ AWS S3 (LocalStack)                         │
│ Auth       │ OAuth 2.0 (Google, Facebook)                │
│ Payments   │ Stripe                                      │
│ AI/LLM     │ LangChain4j + Google Gemini                 │
│ Email      │ SMTP (Jakarta Mail)                         │
│ Metrix     │ Spring Modulith + Actuator                  │
└────────────┴─────────────────────────────────────────────┘
```

## Architecture

```
┌───────────────┐     ┌───────────────┐     ┌───────────────┐
│   Client      │────▶│   REST API    │────▶│  Controllers  │
│  (Frontend)   │     │  /api/shows   │     │  (REST)       │
└───────────────┘     │  /api/tickets │     └───────┬───────┘
                      │  /api/users   │             │
                      └───────────────┘             ▼
                                              ┌───────────────┐
                                              │   Services    │
                                              │  (Business    │
                                              │   Logic)      │
                                              └───┬───┬───┬───┘
                                                  │   │   │
                 ┌────────────────────────────────┘   │   └────────────────┐
                 ▼                                    ▼                    ▼
          ┌──────────────┐                    ┌──────────────┐    ┌──────────────┐
          │   JPA Repos  │                    │   Gemini AI  │    │    Stripe    │
          │  (Postgres)  │                    │  (Language   │    │   Payments   │
          └──────────────┘                    │   Model)     │    └──────────────┘
                                              └──────────────┘
```

## Module Layout

```
src/main/java/com/ticketly/ticketly/
│
├── TicketlyApplication.java          # Entry point
│
├── config/
│   ├── AsyncConfig.java              # Async task executor
│   ├── GeminiConfig.java             # Google Gemini ChatModel bean
│   ├── RedisConfig.java              # Redis cache configuration
│   ├── SecurityConfig.java           # OAuth2 security setup
│   └── StripeConfig.java             # Stripe API key init
│
├── show/
│   ├── Show.java                     # Show entity
│   ├── ShowController.java           # CRUD endpoints
│   ├── ShowRepository.java           # DB access
│   ├── ShowService.java              # Business logic
│   ├── ShowSearchController.java     # AI search endpoint
│   ├── ShowSearchCriteria.java       # Search filter record
│   ├── ShowSearchService.java        # Gemini-powered search
│   └── ShowSpecifications.java       # Dynamic JPA queries
│
├── ticket/
│   ├── Ticket.java                   # Ticket entity
│   ├── TicketController.java         # Booking endpoints
│   ├── TicketRepository.java         # DB access
│   └── TicketService.java            # Booking logic
│
├── user/
│   ├── User.java                     # User entity
│   ├── UserController.java           # User endpoints
│   ├── UserRepository.java           # DB access
│   └── CustomOAuth2UserService.java  # OAuth2 integration
│
├── payment/
│   ├── PaymentController.java        # Payment endpoints
│   └── PaymentService.java           # Stripe integration
│
└── notification/
    └── NotificationService.java      # Email notifications
```

## AI Search Feature

```
User Query ──▶  ┌────────────────────────────────────────────┐
                 │  GET /api/shows/ai-search?q=...            │
                 │                                            │
                 │  ┌──────────────────┐     ┌─────────────┐  │
                 │  │  Gemini          │────▶│  Parse JSON  │  │
                 │  │  ChatModel       │     │  to Record   │  │
                 │  └──────────────────┘     └──────┬──────┘  │
                 │                                  ▼          │
                 │  ┌──────────────────┐     ┌─────────────┐  │
                 │  │  JPA             │◀────│  ShowSearch │  │
                 │  │  Specification   │     │  Criteria   │  │
                 │  └────────┬─────────┘     └─────────────┘  │
                 │           ▼                                 │
                 │  ┌──────────────────┐                       │
                 │  │  PostgreSQL      │                       │
                 │  │  (upcoming only) │                       │
                 │  └──────────────────┘                       │
                 └────────────────────────────────────────────┘
                                  │
                                  ▼
                           JSON Response
                           (List of Shows)
```

### Example

```http
GET /api/shows/ai-search?q=jazz+shows+this+weekend+under+$50
```

Gemini extracts: `{keyword: "jazz", maxPrice: 50, dateFrom: "2026-07-04", dateTo: "2026-07-05"}` → filtered DB query → results.

## Running Locally

```bash
# 1. Set up infrastructure (PostgreSQL, Redis, LocalStack)
docker compose up -d

# 2. Configure environment
cp .env.example .env   # fill in your keys

# 3. Build and run
./mvnw spring-boot:run
```
