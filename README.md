# Spring Boot Starter Kit with Deep Enhanced Spring Security

A production-ready, multi-module Spring Boot starter kit built around a deeply enhanced Spring Security layer. It provides everything you need to bootstrap a secure backend: comprehensive JWT authentication with access/refresh token rotation, role-based access control with granular permissions, token blacklisting, account lockout, rate limiting, audit logging, and more. Fork it, configure your secret, and start building your business logic.

The project ships with two runnable services: an **Auth Service** that handles the entire identity lifecycle, and an **Example Service** (product catalog) that demonstrates how any new microservice can integrate with the auth layer by simply sharing the JWT secret. No `UserDetailsService` needed on the consumer side.

---

## Table of Contents

- [Architecture](#architecture)
- [Quick Start](#quick-start)
- [How Authentication Works](#how-authentication-works)
- [Security Features In Depth](#security-features-in-depth)
- [Module Breakdown](#module-breakdown)
- [Auth Service API](#auth-service-api)
- [Roles and Permissions](#roles-and-permissions)
- [Adding a New Service](#adding-a-new-service)
- [Configuration Reference](#configuration-reference)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [License](#license)

---

## Architecture

```
spring-boot-starter-kit/
├── common/              Shared library: DTOs, base entities, exceptions, audit, pagination
├── security-lib/        Reusable JWT security library with Spring Boot auto-configuration
├── auth-service/        Standalone authentication service                    (port 8080)
├── example-service/     Product CRUD service demonstrating auth integration  (port 8081)
├── docker-compose.yml   PostgreSQL databases + both services
└── docs/                Detailed documentation (API reference, deployment, architecture)
```

**Dependency chain:**

```
common  <--  security-lib  <--  auth-service
                           <--  example-service
```

Both services share the same JWT secret. Tokens issued by `auth-service` are validated by `example-service` through `security-lib`, with zero coupling between them.

---

## Quick Start

### Prerequisites

- Java 21+
- Maven 3.9+ (or use the included `./mvnw` wrapper)
- Docker and Docker Compose

### Option 1: Docker Compose (everything in one command)

```bash
git clone https://github.com/keremsahtiyan/spring-boot-starter-kit.git
cd spring-boot-starter-kit

cp .env.example .env        # review and adjust if needed
docker-compose up --build
```

This starts two PostgreSQL instances and both services. Wait until you see the `Started` log lines, then:

- Auth Service Swagger UI: http://localhost:8080/swagger-ui.html
- Example Service Swagger UI: http://localhost:8081/swagger-ui.html

### Option 2: Local development

```bash
# 1. Start only the databases
docker-compose up -d postgres-auth postgres-example

# 2. Build all modules
./mvnw clean install -DskipTests

# 3. Run auth-service (terminal 1)
java -jar auth-service/target/auth-service-1.0.0-SNAPSHOT.jar

# 4. Run example-service (terminal 2)
java -jar example-service/target/example-service-1.0.0-SNAPSHOT.jar
```

### Try it out

```bash
# Register a user
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"john","email":"john@example.com","password":"Secret@123","firstName":"John","lastName":"Doe"}'

# Login (returns access + refresh tokens)
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usernameOrEmail":"john","password":"Secret@123"}'

# Use the access token on the example-service
curl -s http://localhost:8081/api/v1/products \
  -H "Authorization: Bearer <access_token>"
```

### Default admin account

The `DataInitializer` seeds an admin user on first startup:

| Field | Value |
|-------|-------|
| Username | `admin` |
| Email | `admin@starterkit.com` |
| Password | `Admin@123456` |
| Role | `ROLE_SUPER_ADMIN` (all permissions) |

Change this immediately in production.

---

## How Authentication Works

The authentication system is built around a dual-token strategy with multiple security layers.

### Token lifecycle

```
  Client                Auth Service               Example Service
    |                        |                            |
    |-- POST /auth/login --> |                            |
    |                        | validate credentials       |
    |                        | check account lockout      |
    |                        | check rate limit           |
    |                        | generate access token (JWT)|
    |                        | generate refresh token (DB)|
    |  <-- tokens ---------- |                            |
    |                        |                            |
    |-- GET /products -------|--------------------------> |
    |                        |                  validate JWT signature
    |                        |                  check token blacklist *
    |                        |                  extract roles/permissions
    |                        |                  set SecurityContext
    |  <-- products ---------|-------- response --------- |
    |                        |                            |
    |-- POST /auth/refresh ->|                            |
    |                        | validate refresh token     |
    |                        | check if revoked (theft?)  |
    |                        | revoke old refresh token   |
    |                        | issue new token pair       |
    |  <-- new tokens ------ |                            |
    |                        |                            |
    |-- POST /auth/logout -> |                            |
    |                        | blacklist access token     |
    |                        | revoke refresh token       |
    |  <-- success --------- |                            |

    * Blacklist check only runs if a TokenValidator bean is present
      (auth-service provides one; example-service does not by default)
```

### What goes inside the JWT

**Access token** (short-lived, 15 minutes):

```json
{
  "sub": "550e8400-e29b-41d4-a716-446655440000",
  "username": "john",
  "email": "john@example.com",
  "roles": ["ROLE_USER"],
  "permissions": ["READ_PRODUCTS"],
  "type": "ACCESS",
  "iss": "spring-boot-starter-kit",
  "iat": 1708900000,
  "exp": 1708900900
}
```

**Refresh token**: A UUID stored in the database with device info, IP address, expiration, and a revocation flag. The JWT-based refresh token contains only `sub`, `username`, and `type: REFRESH`. The actual validation happens by looking up the token in the database.

### How `security-lib` integrates with any service

The `JwtAuthenticationFilter` (a `OncePerRequestFilter`) runs on every request:

1. Extracts the `Bearer` token from the `Authorization` header
2. Validates the JWT signature using the shared HMAC key
3. Optionally calls `TokenValidator.isTokenValid(token)` if a bean is present (pluggable blacklist check)
4. Rejects non-`ACCESS` token types
5. Builds a `UserPrincipal` from the JWT claims (id, username, roles, permissions)
6. Sets a `UsernamePasswordAuthenticationToken` in the `SecurityContext`

The consuming service never needs to call the auth-service or look up a database. Everything is self-contained in the signed JWT. The `@PreAuthorize` annotations work directly against the roles and permissions extracted from the token.

---

## Security Features In Depth

### Token blacklisting

When a user logs out, the access token is hashed (MD5) and stored in a `token_blacklist` table with its expiration time. The `BlacklistTokenValidator` (implements `TokenValidator`) checks incoming tokens against this table. Expired entries are cleaned up every 6 hours by the `TokenCleanupScheduler`.

This is opt-in per service. Auth-service has `BlacklistTokenValidator` wired automatically. Other services can implement `TokenValidator` or rely on the token's short TTL (15 minutes).

### Refresh token rotation and theft detection

Every time a refresh token is used, the old one is revoked and a new one is issued. If a revoked refresh token is presented again, the system assumes theft: an attacker is replaying a stolen token. The response is immediate -- **all refresh tokens for that user are revoked**, terminating every active session.

```
Normal flow:         RT-1 (valid) --> revoke RT-1, issue RT-2
Theft scenario:      RT-1 (revoked, reused!) --> revoke ALL user tokens
```

Each refresh token also records the device info (`User-Agent`) and IP address for forensic analysis.

### Account lockout

The `LoginAttemptService` tracks failed login attempts by email address. After **5 consecutive failures** within **30 minutes**, the account is locked. The lockout clears itself after the configured duration. Both thresholds are configurable:

```yaml
app:
  security:
    max-failed-attempts: 5
    lockout-duration-minutes: 30
```

### Rate limiting

Auth endpoints (register, login, forgot-password) are protected by Bucket4j in-memory rate limiting:

- **10 requests per minute** per IP address
- Greedy refill strategy (tokens replenish instantly)
- Returns `429 Too Many Requests` when the limit is exceeded

### Password security

- Passwords are hashed with **BCrypt** (strength 12)
- Password reset uses expiring one-time tokens stored in the database
- Email verification is feature-flagged and uses the same token pattern

### Audit logging

The `@Auditable` annotation (backed by an AOP aspect) logs user actions to an `audit_logs` table:

```java
@PostMapping
@PreAuthorize("hasAuthority('WRITE_PRODUCTS')")
@Auditable(action = AuditAction.CREATE, entity = "Product")
public ResponseEntity<ApiResponse<ProductResponse>> createProduct(...) {
```

Each audit entry captures: user ID, username, action, entity type, entity ID, IP address, user agent, and timestamp. Admin users can query audit logs through `GET /api/v1/admin/audit-logs`.

---

## Module Breakdown

### `common` -- Shared foundation

The common module has zero Spring Boot runtime dependencies (it's a plain library JAR). Every other module depends on it.

| Component | Purpose |
|-----------|---------|
| `BaseEntity` | Abstract JPA entity with UUID primary key, `createdAt`, `updatedAt` (auto-populated) |
| `AuditableEntity` | Extends `BaseEntity` with `createdBy`, `updatedBy` (populated from SecurityContext) |
| `ApiResponse<T>` | Generic response wrapper: `{success, message, data, errors, timestamp}` |
| `PagedResponse<T>` | Pagination wrapper: `{content, pageNumber, pageSize, totalElements, totalPages, first, last}` with a static `from(Page<T>)` factory |
| `PaginationRequest` | Request DTO with `page`, `size`, `sortBy`, `sortDirection` and a `toPageable()` helper |
| `ErrorResponse` | Error response with `status`, `error`, `message`, `path`, `timestamp`, nested `fieldErrors` |
| `GlobalExceptionHandler` | `@RestControllerAdvice` that maps all exception types to consistent JSON error responses |
| Custom exceptions | `ResourceNotFoundException` (404), `BadRequestException` (400), `ConflictException` (409), `UnauthorizedException` (401), `ForbiddenException` (403), `RateLimitExceededException` (429) |
| `@Auditable` + `AuditAspect` | AOP-based audit logging annotation |
| `SpringSecurityAuditorAware` | Provides the current username for `@CreatedBy` / `@LastModifiedBy` JPA auditing |

### `security-lib` -- Drop-in JWT security

A Spring Boot auto-configured library. Add it as a dependency, set `app.jwt.secret` in your YAML, and the JWT filter activates automatically.

| Component | Purpose |
|-----------|---------|
| `JwtTokenProvider` | Generates and validates JWT tokens using HMAC-SHA with JJWT 0.12.6 |
| `JwtAuthenticationFilter` | `OncePerRequestFilter` that extracts, validates, and sets the `SecurityContext` |
| `TokenValidator` | Functional interface for pluggable token validation (e.g., blacklist checking) |
| `UserPrincipal` | Carries user ID, username, roles, permissions through the `SecurityContext` |
| `TokenClaims` | DTO for parsed JWT claims |
| `SecurityUtils` | Static helpers: `getCurrentUser()`, `getCurrentUserId()`, `getCurrentUsername()`, `hasRole()`, `hasPermission()` |
| `JwtProperties` | `@ConfigurationProperties` binding for `app.jwt.*` |
| `SecurityLibAutoConfiguration` | `@AutoConfiguration` entry point that scans and configures all beans |

### `auth-service` -- Full authentication service

Handles the complete identity lifecycle: registration, login, token management, password reset, email verification, admin user management, and audit logging.

**Database entities**: `User`, `Role`, `Permission`, `RefreshToken`, `TokenBlacklist`, `PasswordResetToken`, `EmailVerificationToken`, `LoginAttempt`, `AuditLog`

**Schema management**: 8 Flyway migration files (`V1` through `V8`) create all tables with proper indexes, foreign keys, and constraints. Hibernate `ddl-auto: update` handles minor drift.

**Key services**: `AuthServiceImpl`, `LoginAttemptService`, `RefreshTokenService`, `TokenBlacklistService`, `EmailVerificationService`, `PasswordResetService`, `RateLimitService`, `UserService`, `TokenCleanupScheduler`, `DataInitializer`

### `example-service` -- Integration reference

A product catalog CRUD service that demonstrates how to consume auth-service tokens. Its `SecurityConfig` has no `UserDetailsService` -- it relies entirely on `security-lib`'s `JwtAuthenticationFilter` to parse the JWT and populate the `SecurityContext`.

**Entities**: `Category`, `Product` (both extend `AuditableEntity`)

**3 Flyway migrations**: categories, products, audit_logs

**Demonstrates**: `@PreAuthorize` with roles and permissions, `@Auditable` annotation, `SecurityUtils.getCurrentUsername()`, `PaginationRequest.toPageable()`, `PagedResponse.from(page)`, public vs authenticated vs admin-only endpoints.

---

## Auth Service API

### Public endpoints (no authentication required)

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/auth/register` | Register a new user account |
| `POST` | `/api/v1/auth/login` | Login with username or email |
| `POST` | `/api/v1/auth/refresh-token` | Exchange refresh token for new token pair |
| `GET` | `/api/v1/auth/verify-email?token=` | Verify email address |
| `POST` | `/api/v1/auth/forgot-password` | Request password reset email |
| `POST` | `/api/v1/auth/reset-password` | Confirm password reset with token |

### Authenticated endpoints

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/auth/logout` | Logout (blacklists access token, revokes refresh token) |
| `POST` | `/api/v1/auth/resend-verification` | Resend email verification |
| `GET` | `/api/v1/users/me` | Get current user profile |
| `PUT` | `/api/v1/users/me` | Update profile (firstName, lastName, phone, avatar) |
| `PUT` | `/api/v1/users/me/password` | Change password |
| `DELETE` | `/api/v1/users/me` | Delete own account |

### Admin endpoints (requires `ROLE_ADMIN` or `ROLE_SUPER_ADMIN`)

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/v1/admin/users` | List all users (paginated) |
| `GET` | `/api/v1/admin/users/{id}` | Get user by ID |
| `PUT` | `/api/v1/admin/users/{id}/roles` | Update user roles |
| `PUT` | `/api/v1/admin/users/{id}/lock` | Lock or unlock account |
| `DELETE` | `/api/v1/admin/users/{id}` | Delete user |
| `GET` | `/api/v1/admin/audit-logs` | View audit logs (paginated) |

Full API documentation with request/response examples: [docs/auth-api.md](docs/auth-api.md)

---

## Roles and Permissions

The system implements a two-level authorization model. Roles are assigned to users. Permissions are assigned to roles. Both are embedded in the JWT, so authorization decisions are made locally without network calls.

### Default roles

| Role | Assigned permissions |
|------|---------------------|
| `ROLE_USER` | `READ_PRODUCTS` |
| `ROLE_MODERATOR` | `READ_PRODUCTS`, `WRITE_PRODUCTS`, `READ_USERS` |
| `ROLE_ADMIN` | All 9 permissions |
| `ROLE_SUPER_ADMIN` | All 9 permissions |

### All available permissions

| Category | Permission | Description |
|----------|-----------|-------------|
| Users | `READ_USERS` | View user accounts |
| Users | `WRITE_USERS` | Create/update users |
| Users | `DELETE_USERS` | Delete user accounts |
| Products | `READ_PRODUCTS` | View products |
| Products | `WRITE_PRODUCTS` | Create/update products |
| Products | `DELETE_PRODUCTS` | Delete products |
| Admin | `MANAGE_ROLES` | Assign/revoke roles |
| Admin | `VIEW_AUDIT_LOGS` | View audit trail |
| Admin | `MANAGE_SETTINGS` | Manage system settings |

### Using in controllers

```java
// Check by role
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")

// Check by permission
@PreAuthorize("hasAuthority('WRITE_PRODUCTS')")

// Combined: role OR permission
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN') or hasAuthority('DELETE_PRODUCTS')")

// Programmatic check
if (SecurityUtils.hasRole("ROLE_ADMIN")) { ... }
if (SecurityUtils.hasPermission("WRITE_PRODUCTS")) { ... }
```

---

## Adding a New Service

Creating a new microservice that authenticates against `auth-service` takes four steps.

### 1. Add the Maven dependencies

```xml
<dependencies>
    <dependency>
        <groupId>com.springstarterkit</groupId>
        <artifactId>common</artifactId>
        <version>${project.version}</version>
    </dependency>
    <dependency>
        <groupId>com.springstarterkit</groupId>
        <artifactId>security-lib</artifactId>
        <version>${project.version}</version>
    </dependency>
    <!-- Spring Boot starters you need -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
</dependencies>
```

### 2. Configure the JWT secret

Use the **same secret** as auth-service in your `application.yml`:

```yaml
app:
  jwt:
    secret: ${JWT_SECRET}
    issuer: spring-boot-starter-kit
```

### 3. Create a SecurityConfig

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/public/**").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

No `UserDetailsService`, no `PasswordEncoder`, no `AuthenticationManager`. The JWT filter from `security-lib` handles everything.

### 4. Use `@PreAuthorize` and `SecurityUtils` in your code

```java
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @PreAuthorize("hasAuthority('CREATE_ORDERS')")
    @Auditable(action = AuditAction.CREATE, entity = "Order")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {

        String currentUser = SecurityUtils.getCurrentUsername();
        OrderResponse order = orderService.create(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Order created", order));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<OrderResponse>>> listOrders(
            @Valid PaginationRequest pagination) {

        PagedResponse<OrderResponse> orders = orderService.findAll(pagination);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }
}
```

That's it. The new service validates JWTs from `auth-service` and enforces role/permission checks with zero additional infrastructure.

---

## Configuration Reference

### JWT settings (`app.jwt.*`)

| Property | Default | Description |
|----------|---------|-------------|
| `app.jwt.secret` | Dev-only Base64 key | HMAC signing key. **Must change in production.** Generate with `openssl rand -base64 64` |
| `app.jwt.access-token-expiration-ms` | `900000` (15 min) | Access token lifetime |
| `app.jwt.refresh-token-expiration-ms` | `604800000` (7 days) | Refresh token lifetime |
| `app.jwt.issuer` | `spring-boot-starter-kit` | JWT issuer claim |

### Security settings (`app.security.*`)

| Property | Default | Description |
|----------|---------|-------------|
| `app.security.max-failed-attempts` | `5` | Failed logins before account lockout |
| `app.security.lockout-duration-minutes` | `30` | Lockout duration in minutes |

### Feature flags (`app.features.*`)

| Property | Default | Description |
|----------|---------|-------------|
| `app.features.email-verification` | `false` | Require email verification before login |

### Email settings

| Property | Default | Description |
|----------|---------|-------------|
| `app.email.provider` | `console` | Email backend. `console` logs to stdout; configure Spring Mail for production |

### Database

| Property | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5433` (auth) / `5434` (example) | PostgreSQL port |
| `DB_NAME` | `auth_db` / `example_db` | Database name |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | `postgres` | Database password |

### Production profile

The project includes `application-prod.yml` profiles with tighter defaults:

```bash
SPRING_PROFILES_ACTIVE=prod java -jar auth-service.jar
```

- Access token TTL reduced to 10 minutes
- Email verification enforced
- Log level set to `WARN` / `INFO`
- SQL logging disabled

---

## Project Structure

```
common/
  src/main/java/com/springstarterkit/common/
  ├── audit/           @Auditable annotation, AuditAspect, AuditLog entity,
  |                    AuditLogService, SpringSecurityAuditorAware
  ├── config/          JPA auditing config, OpenAPI base config
  ├── constant/        AppConstants (pagination defaults, header names)
  ├── dto/             ApiResponse, PagedResponse, PaginationRequest, ErrorResponse
  ├── entity/          BaseEntity (UUID + timestamps), AuditableEntity (+ createdBy/updatedBy)
  └── exception/       GlobalExceptionHandler, BaseException, ResourceNotFoundException,
                       BadRequestException, ConflictException, UnauthorizedException,
                       ForbiddenException, RateLimitExceededException

security-lib/
  src/main/java/com/springstarterkit/security/
  ├── config/          SecurityLibAutoConfiguration, JwtProperties
  ├── filter/          JwtAuthenticationFilter
  ├── model/           UserPrincipal, TokenClaims
  ├── service/         JwtTokenProvider, TokenValidator (interface)
  └── util/            SecurityUtils

auth-service/
  src/main/java/com/springstarterkit/auth/
  ├── config/          SecurityConfig, OpenApiConfig
  ├── controller/      AuthController, UserController, AdminController
  ├── dto/             LoginRequest, RegisterRequest, AuthResponse, UserResponse, etc.
  ├── entity/          User, Role, Permission, RefreshToken, TokenBlacklist,
  |                    PasswordResetToken, EmailVerificationToken, LoginAttempt
  ├── enums/           RoleName, PermissionName, TokenType, AuthProvider
  ├── init/            DataInitializer (seeds roles, permissions, admin user)
  ├── mapper/          UserMapper (MapStruct)
  ├── repository/      JPA repositories for all entities
  ├── scheduler/       TokenCleanupScheduler (runs every 6 hours)
  ├── security/        CustomUserDetails, CustomUserDetailsService, BlacklistTokenValidator
  └── service/         AuthService, UserService, RefreshTokenService,
                       TokenBlacklistService, LoginAttemptService,
                       EmailVerificationService, PasswordResetService,
                       RateLimitService, ConsoleEmailService

example-service/
  src/main/java/com/springstarterkit/example/
  ├── config/          SecurityConfig (no UserDetailsService needed)
  ├── controller/      ProductController, CategoryController
  ├── dto/             CreateProductRequest, ProductResponse, etc.
  ├── entity/          Product, Category (both extend AuditableEntity)
  ├── mapper/          ProductMapper, CategoryMapper (MapStruct)
  ├── repository/      ProductRepository, CategoryRepository
  └── service/         ProductService, CategoryService
```

---

## Tech Stack

| Technology | Version | Purpose |
|-----------|---------|---------|
| Java | 21 | Language runtime |
| Spring Boot | 3.4.3 | Application framework |
| Spring Security | 6.x | Authentication and authorization framework |
| PostgreSQL | 16 | Database |
| JJWT | 0.12.6 | JWT token generation and validation |
| Flyway | Managed by Spring Boot | Database migration |
| MapStruct | 1.6.3 | Compile-time object mapping |
| Lombok | 1.18.42 | Boilerplate reduction |
| springdoc-openapi | 2.7.0 | Swagger UI and OpenAPI 3.0 documentation |
| Bucket4j | 8.10.1 | In-memory rate limiting |
| Docker | - | Containerization |

---

## Further Reading

- [Architecture and Design Decisions](docs/architecture.md)
- [Auth API Reference](docs/auth-api.md)
- [Getting Started Guide](docs/getting-started.md)
- [Production Deployment](docs/deployment.md)

---

## License

[MIT](LICENSE) -- Kerem Sahtiyan
