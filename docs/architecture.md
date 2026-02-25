# Architecture

## Overview

The Spring Boot Starter Kit follows a multi-module Maven architecture designed for clean separation of concerns and maximum reusability.

```
                    ┌─────────────┐
                    │   common    │  Shared DTOs, entities, exceptions, audit
                    └──────┬──────┘
                           │
                    ┌──────┴──────┐
                    │ security-lib│  JWT validation, auto-configured filter
                    └──────┬──────┘
                           │
              ┌────────────┼────────────┐
              │                         │
       ┌──────┴──────┐          ┌──────┴──────┐
       │ auth-service │          │example-serv.│  Any new service
       └─────────────┘          └─────────────┘
```

## Module Details

### common

A plain Java library (no Spring Boot plugin) containing:

- **Base entities** (`BaseEntity`, `AuditableEntity`) with UUID primary keys and JPA auditing
- **Standard DTOs** (`ApiResponse`, `PagedResponse`, `PaginationRequest`, `ErrorResponse`)
- **Custom exceptions** with HTTP status mapping and a `GlobalExceptionHandler`
- **AOP audit logging** via `@Auditable` annotation and `AuditAspect`
- **JPA auditing configuration** for automatic `createdBy`/`updatedBy` population

Every service in the ecosystem depends on this module.

### security-lib

A Spring Boot auto-configuration library that provides:

- **`JwtTokenProvider`** - Generates and validates JWT tokens using HMAC-SHA256
- **`JwtAuthenticationFilter`** - A `OncePerRequestFilter` that extracts the Bearer token from the `Authorization` header, validates it, and populates the `SecurityContext`
- **`UserPrincipal`** - Carries user identity (id, username, email, roles, permissions) through the security context
- **`SecurityUtils`** - Static helpers for accessing the current user from anywhere in the code

Auto-configuration is registered via `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. Any service that adds `security-lib` as a dependency and configures the JWT secret automatically gets JWT validation.

### auth-service

The standalone authentication and authorization service. It is the **only** service that:

- Has a `UserDetailsService` (loads users from the database)
- Issues JWT tokens (access + refresh)
- Manages user accounts, roles, and permissions
- Handles password resets and email verification

### example-service

A Product CRUD service that demonstrates how to integrate with `auth-service`. Key design decision: **it has no `UserDetailsService`**. It relies entirely on `security-lib`'s `JwtAuthenticationFilter` to parse JWTs issued by `auth-service`. This is the intended integration pattern for all new services.

## JWT Token Flow

```
1. User registers/logs in via auth-service
   POST /api/v1/auth/login → { accessToken, refreshToken }

2. User calls example-service with the access token
   GET /api/v1/products -H "Authorization: Bearer <accessToken>"

3. JwtAuthenticationFilter (from security-lib) validates the token
   → Extracts claims → Creates UserPrincipal → Sets SecurityContext

4. Controller uses @PreAuthorize or SecurityUtils to check permissions

5. When access token expires, client uses refresh token
   POST /api/v1/auth/refresh-token → { newAccessToken, newRefreshToken }
   (old refresh token is revoked - token rotation)

6. On logout, access token is blacklisted + refresh token is revoked
   POST /api/v1/auth/logout
```

## JWT Token Structure

```json
{
  "sub": "550e8400-e29b-41d4-a716-446655440000",
  "username": "john@example.com",
  "roles": ["ROLE_USER"],
  "permissions": ["READ_PRODUCTS"],
  "type": "ACCESS",
  "iss": "spring-boot-starter-kit",
  "iat": 1700000000,
  "exp": 1700000900
}
```

## Security Design Decisions

### Stateless JWT with Blacklisting

Pure stateless JWT cannot support immediate logout. We use a hybrid approach:
- Tokens are validated statelessly (signature + expiration)
- On logout, the access token's SHA-256 hash is stored in the `token_blacklist` table
- The `JwtAuthenticationFilter` in `auth-service` checks the blacklist (only `auth-service` does this, not other services)
- A scheduled job cleans up expired blacklist entries every 6 hours

### Refresh Token Rotation

Each time a refresh token is used, a new one is issued and the old one is revoked. If someone tries to use an already-revoked refresh token, this indicates potential token theft, so **all** of that user's refresh tokens are revoked.

### Account Lockout

After 5 failed login attempts within 30 minutes, the account is locked. The `LoginAttemptService` tracks attempts by email and IP address.

### Rate Limiting

Bucket4j provides in-memory rate limiting at 10 requests per minute per IP address on sensitive endpoints (register, login, forgot-password). For production at scale, replace with a Redis-backed implementation.

## Database Schema

Each service has its own PostgreSQL database:
- `auth-service` → `auth_db` (port 5432)
- `example-service` → `example_db` (port 5433)

Migrations are managed by Flyway. Schema is created via versioned SQL files in `src/main/resources/db/migration/`.

### auth_db Tables

| Table | Purpose |
|-------|---------|
| users | User accounts |
| roles | ROLE_USER, ROLE_MODERATOR, ROLE_ADMIN, ROLE_SUPER_ADMIN |
| permissions | Granular permissions (READ_PRODUCTS, WRITE_USERS, etc.) |
| user_roles | Many-to-many join table |
| role_permissions | Many-to-many join table |
| refresh_tokens | Active refresh tokens per user/device |
| password_reset_tokens | Expiring password reset tokens |
| email_verification_tokens | Expiring email verification tokens |
| token_blacklist | SHA-256 hashes of revoked access tokens |
| login_attempts | Failed login tracking for account lockout |
| audit_logs | Audit trail for all tracked actions |

### example_db Tables

| Table | Purpose |
|-------|---------|
| categories | Product categories |
| products | Products with category reference |
| audit_logs | Audit trail |
