# Deployment Guide

## Production Checklist

Before deploying to production, make sure to:

### 1. Generate a Strong JWT Secret

```bash
openssl rand -base64 64
```

Set it as the `JWT_SECRET` environment variable. **Never** use the default development secret in production.

### 2. Change Default Admin Credentials

After first startup, immediately change the default admin password (`Admin@123456`) via the API:

```bash
curl -X PUT http://localhost:8080/api/v1/users/me/password \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "currentPassword": "Admin@123456",
    "newPassword": "YourSecureProductionPassword@123"
  }'
```

### 3. Enable Email Verification

Use the `prod` profile or set:

```yaml
app:
  features:
    email-verification: true
  email:
    provider: smtp
```

Configure Spring Mail:

```yaml
spring:
  mail:
    host: smtp.gmail.com
    port: 587
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true
```

### 4. Use Separate Database Credentials

Each service should have its own database user with minimal required permissions.

### 5. Configure CORS

Add CORS configuration to your `SecurityConfig` if your frontend is on a different domain.

### 6. Set Up HTTPS

Use a reverse proxy (Nginx, Traefik) with TLS termination in front of the services.

---

## Docker Production Deployment

### Build Images

```bash
docker-compose build
```

### Run with Production Settings

```bash
SPRING_PROFILES_ACTIVE=prod \
JWT_SECRET=$(openssl rand -base64 64) \
DB_PASSWORD=strong_password_here \
docker-compose up -d
```

### Health Checks

Both services expose Spring Actuator health endpoint (if you add `spring-boot-starter-actuator`):

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
```

---

## Cloud Deployment

### AWS (ECS / EKS)

1. Push images to Amazon ECR
2. Create RDS PostgreSQL instances for each service
3. Deploy as ECS tasks or Kubernetes pods
4. Use AWS Secrets Manager for JWT_SECRET and DB credentials
5. Put an ALB in front with HTTPS

### Railway / Render / Fly.io

1. Connect your GitHub repository
2. Set environment variables (JWT_SECRET, DB_*, SPRING_PROFILES_ACTIVE=prod)
3. Each service can be deployed as a separate web service
4. Use the platform's managed PostgreSQL for databases

---

## Monitoring

### Logging

Production profile uses WARN level by default. Adjust per-package logging via environment:

```yaml
logging:
  level:
    root: WARN
    com.springstarterkit: INFO
```

### Key Metrics to Monitor

- Authentication failure rate (high rate may indicate brute force)
- Token refresh rate
- Account lockout events (visible in audit logs)
- API response times
- Database connection pool usage

### Audit Logs

All tracked actions are stored in the `audit_logs` table and accessible via:

```
GET /api/v1/admin/audit-logs
```

---

## Scaling Considerations

### Stateless Services

Both `auth-service` and `example-service` are stateless (JWT-based), so they can be horizontally scaled behind a load balancer.

### Rate Limiting

The default Bucket4j rate limiter is in-memory, meaning each instance has its own counter. For multi-instance deployments, replace with a Redis-backed implementation:

1. Add `spring-boot-starter-data-redis` dependency
2. Replace `ConcurrentHashMap` in `RateLimitService` with Redis-backed buckets

### Token Blacklist

The token blacklist is checked per-request in `auth-service`. For high throughput:
- Add a Redis cache in front of the database check
- The blacklist only needs to hold tokens until their natural expiration (15 min for access tokens)

### Database

- Use connection pooling (HikariCP is included by default)
- Add read replicas for query-heavy workloads
- Run the `TokenCleanupScheduler` on a single instance (use `@SchedulerLock` with ShedLock for distributed environments)
