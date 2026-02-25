# Getting Started

## Prerequisites

- **Java 21+** - [Download](https://adoptium.net/)
- **Maven 3.9+** - [Download](https://maven.apache.org/download.cgi)
- **Docker & Docker Compose** - [Download](https://docs.docker.com/get-docker/)

## Setup

### 1. Clone the Repository

```bash
git clone https://github.com/your-username/spring-boot-starter-kit.git
cd spring-boot-starter-kit
```

### 2. Start the Databases

```bash
docker-compose up -d postgres-auth postgres-example
```

This starts:
- `postgres-auth` on port **5432** (database: `auth_db`)
- `postgres-example` on port **5433** (database: `example_db`)

### 3. Build All Modules

```bash
mvn clean install
```

### 4. Run the Auth Service

```bash
cd auth-service
mvn spring-boot:run
```

On first startup, the `DataInitializer` will:
- Create all roles (USER, MODERATOR, ADMIN, SUPER_ADMIN)
- Create all permissions (READ_USERS, WRITE_PRODUCTS, etc.)
- Create a default admin user: `admin@starterkit.com` / `Admin@123456`

Swagger UI: http://localhost:8080/swagger-ui.html

### 5. Run the Example Service

In a separate terminal:

```bash
cd example-service
mvn spring-boot:run
```

Swagger UI: http://localhost:8081/swagger-ui.html

## Testing the Auth Flow

### Register a User

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "Test@12345",
    "firstName": "Test",
    "lastName": "User"
  }'
```

### Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "Test@12345"
  }'
```

Save the `accessToken` from the response.

### Access a Protected Endpoint

```bash
# This should work (public endpoint)
curl http://localhost:8081/api/v1/products

# This requires authentication
curl -X POST http://localhost:8081/api/v1/products \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -d '{
    "name": "Test Product",
    "description": "A test product",
    "price": 29.99,
    "stockQuantity": 100,
    "sku": "TEST-001"
  }'
```

Note: A regular user with `ROLE_USER` only has `READ_PRODUCTS` permission. To create products, you need `WRITE_PRODUCTS`. Login as admin or assign the MODERATOR role to your user.

### Login as Admin

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@starterkit.com",
    "password": "Admin@123456"
  }'
```

### Assign a Role to a User

Using the admin token:

```bash
curl -X PUT http://localhost:8080/api/v1/admin/users/USER_ID/roles \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ADMIN_ACCESS_TOKEN" \
  -d '{
    "roles": ["ROLE_USER", "ROLE_MODERATOR"]
  }'
```

## Configuration

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | `localhost` | Database host |
| `DB_PORT` | `5432` / `5433` | Database port |
| `DB_NAME` | `auth_db` / `example_db` | Database name |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |
| `JWT_SECRET` | dev default | Base64-encoded HMAC secret |

### Spring Profiles

| Profile | Description |
|---------|-------------|
| `default` | Development settings |
| `dev` | Verbose SQL logging, debug logging |
| `prod` | Shorter token expiry, email verification enabled, minimal logging |

Run with a profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Using Docker Compose for Everything

```bash
# Copy environment template
cp .env.example .env

# Edit .env as needed, then:
docker-compose up --build
```

This builds and starts all four containers (2 databases + 2 services).
