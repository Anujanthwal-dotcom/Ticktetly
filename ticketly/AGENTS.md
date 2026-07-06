# Ticketly — Agent Instructions


## Build Gotchas (Java 25 + Spring Boot 4)
- **Lombok + JDK 25**: `<annotationProcessorPaths>` must list Lombok in `pom.xml` — javac doesn't run annotation processors by default. If you see `cannot find symbol` for getters/setters, check this.
- **Spring Boot 4 starter**: use `langchain4j-spring-boot4-starter` (not `langchain4j-spring-boot-starter` which is for Boot 3).
- **LangChain4j 1.17.0**: class renamed from `ChatLanguageModel` → `ChatModel`. Import `dev.langchain4j.model.chat.ChatModel`.
- **Tests**: `contextLoads` requires Docker Compose running (PostgreSQL at `localhost:7001`). Test will fail without it.

## Architecture
- **Modular monolith** packages: `show/`, `ticket/`, `user/`, `payment/`, `notification/`, `config/`, `aisearch/`.
- **No role-based auth** — ownership checks at service layer via `show.getCreatedBy().getId().equals(user.getId())`.
- **OAuth2 only** (Google, Facebook) — session stored in Redis (`spring.session.store-type: redis`). No password login.
- **Public endpoints** (permitAll): `GET /api/shows`, `/api/shows/past`, `/api/shows/search`, `/api/ai-search/search`. Everything else requires auth.
- **Lazy + JOIN FETCH**: all `@ManyToOne` are `FetchType.LAZY`. Custom repository queries use `JOIN FETCH` to avoid `LazyInitializationException`.
- **DTOs only**: never serialize entities directly. Use `ShowResponse`, `TicketResponse`, `UserResponse`.

## Payment Security (verified patterns)
- **Server-side price**: amount derived from `show.price` in controller — user cannot manipulate.
- **Verify before book**: `verifyPayment()` checks status = `succeeded`, `receiptEmail` matches auth user, amount matches show price. Uses `Objects.equals()` for null-safety.
- **Double-use prevention**: `paymentIntentId` has `@Column(unique = true)` at DB level + service-layer check at top of `bookTicket()`.
- **Webhook**: signature verified via `Webhook.constructEvent`. Handles `payment_intent.succeeded`, `payment_intent.payment_failed`, `charge.refunded` polymorphically (Charge vs PaymentIntent).
- **Price-to-cents**: always `.setScale(0, RoundingMode.HALF_UP)` before `.longValue()` — truncation loses partial cents.

## OWASP Compliance Guidelines
Apply these when modifying security-relevant code:

1. **Broken Access Control** — ownership checks at service layer (not just controller). Every `GET /{id}` must verify the resource belongs to the current user. New public endpoints must be explicitly added to the `permitAll` list, prefixed with `/`.
2. **Injection** — always use parameterized JPQL (`:param`) or Criteria API. Never concatenate user input into queries. Add `@Size(max = 200)` on `@RequestParam` search inputs to prevent DoS.
3. **Cryptographic Failures** — HTTPS enforced via `requiresChannel()` in production config. No secrets in code or committed files; `.env` must stay in `.gitignore`. Stripe webhook secret verified every request.
4. **Security Misconfiguration** — CSRF disabled (accepted for SPA); do not re-enable without SameSite cookie config. Add `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Strict-Transport-Security` headers. Disable `show-sql` and debug logging in production. Add `sessionManagement().sessionFixation().migrateSession()`.
5. **Authentication** — OAuth2 only; no password storage. CustomOAuth2UserService must handle unknown providers with `OAuth2AuthenticationException` (not empty strings that violate DB constraints). Session timeout configured explicitly.
6. **Logging & Monitoring** — log security events (auth failures, payment failures, rate limit hits). Never log secrets, tokens, or full Stripe error messages client-side. Use `log.error(msg, e)` with generic user-facing responses.
7. **Rate Limiting** — `X-Forwarded-For` header can be spoofed; prefer `request.getRemoteAddr()` or configure a trusted proxy chain. New rate-limited endpoints must add bucket eviction to prevent memory leaks.

## Known Pitfalls
- **Webhook permitAll typo**: the path string `api/payments/webhook` is missing leading `/`. Should be `/api/payments/webhook`. Fix in `SecurityConfig.java` if Stripe webhooks get 401.
- **No input length limits**: `@RequestParam String q` in search endpoints has no `@Size(max=...)` — DoS vector.
- **No session fixation protection**: add `sessionManagement().sessionFixation().migrateSession()` and `deleteCookies("JSESSIONID")` on logout.
- **No security headers**: CSP, HSTS, X-Frame-Options, X-Content-Type-Options not set.
- **No pagination**: `GET /api/shows` and `GET /api/tickets` return unbounded lists.

## Caching
- Redis cache entries: `upcomingShows`, `pastShows`, `showDetails`.
- `@CacheEvict` on create/delete (`upcomingShows`, `pastShows` on create; `upcomingShows`, `pastShows`, `showDetails` on delete).

## Rate Limiting (Bucket4j)
- `GET /api/ai-search/search`: 10 req/min/IP
- `POST /api/payments/create-intent`: 5 req/min/IP
- `GET /api/shows/search`: 10 req/min/IP
- Buckets cleaned up after 5 min idle. Uses `compute()` for atomic touch.
