# Auth API Documentation

Base URL: `http://localhost:8080`

All responses follow the standard `ApiResponse` format:

```json
{
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "errors": null,
  "timestamp": "2024-01-01T00:00:00Z"
}
```

---

## Authentication

### Register

`POST /api/v1/auth/register`

Rate limited: 10 requests/minute per IP.

**Request:**
```json
{
  "username": "johndoe",
  "email": "john@example.com",
  "password": "SecurePass@123",
  "firstName": "John",
  "lastName": "Doe"
}
```

**Password requirements:** Minimum 8 characters, must contain at least one uppercase letter, one lowercase letter, one digit, and one special character.

**Response (201):**
```json
{
  "success": true,
  "message": "Registration successful",
  "data": {
    "accessToken": "eyJhbGciOi...",
    "refreshToken": "a1b2c3d4-...",
    "tokenType": "Bearer",
    "expiresIn": 900000,
    "user": {
      "id": "550e8400-...",
      "username": "johndoe",
      "email": "john@example.com",
      "firstName": "John",
      "lastName": "Doe",
      "emailVerified": false,
      "roles": ["ROLE_USER"],
      "permissions": ["READ_PRODUCTS"],
      "createdAt": "2024-01-01T00:00:00"
    }
  }
}
```

If email verification is enabled (`app.features.email-verification=true`), a verification email will be sent and the user must verify before the account is fully active.

---

### Login

`POST /api/v1/auth/login`

Rate limited: 10 requests/minute per IP. Account locked after 5 failed attempts for 30 minutes.

**Request:**
```json
{
  "email": "john@example.com",
  "password": "SecurePass@123"
}
```

**Response (200):**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOi...",
    "refreshToken": "a1b2c3d4-...",
    "tokenType": "Bearer",
    "expiresIn": 900000,
    "user": { ... }
  }
}
```

**Error (401):** Invalid credentials
**Error (423):** Account locked due to too many failed attempts

---

### Refresh Token

`POST /api/v1/auth/refresh-token`

Implements token rotation: the old refresh token is revoked and a new one is issued.

**Request:**
```json
{
  "refreshToken": "a1b2c3d4-..."
}
```

**Response (200):**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOi...",
    "refreshToken": "e5f6g7h8-...",
    "tokenType": "Bearer",
    "expiresIn": 900000,
    "user": { ... }
  }
}
```

If a revoked refresh token is used (potential theft), all of the user's refresh tokens are immediately revoked.

---

### Logout

`POST /api/v1/auth/logout`

Requires: `Authorization: Bearer <accessToken>`

**Request:**
```json
{
  "refreshToken": "a1b2c3d4-..."
}
```

**Response (200):**
```json
{
  "success": true,
  "message": "Logged out successfully"
}
```

The access token is blacklisted (SHA-256 hash stored in DB) and the refresh token is revoked.

---

### Verify Email

`GET /api/v1/auth/verify-email?token=<verification-token>`

Only active when `app.features.email-verification=true`.

**Response (200):**
```json
{
  "success": true,
  "message": "Email verified successfully"
}
```

---

### Resend Verification Email

`POST /api/v1/auth/resend-verification`

Requires: `Authorization: Bearer <accessToken>`

**Response (200):**
```json
{
  "success": true,
  "message": "Verification email sent"
}
```

---

### Forgot Password

`POST /api/v1/auth/forgot-password`

Rate limited. Does not reveal whether the email exists (prevents enumeration).

**Request:**
```json
{
  "email": "john@example.com"
}
```

**Response (200):** Always returns success regardless of whether the email exists.
```json
{
  "success": true,
  "message": "If the email exists, a password reset link has been sent"
}
```

---

### Reset Password

`POST /api/v1/auth/reset-password`

**Request:**
```json
{
  "token": "reset-token-from-email",
  "newPassword": "NewSecurePass@456"
}
```

**Response (200):**
```json
{
  "success": true,
  "message": "Password reset successfully"
}
```

---

## User Profile

All endpoints require `Authorization: Bearer <accessToken>`.

### Get Current User

`GET /api/v1/users/me`

**Response (200):**
```json
{
  "success": true,
  "data": {
    "id": "550e8400-...",
    "username": "johndoe",
    "email": "john@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "phoneNumber": null,
    "avatarUrl": null,
    "emailVerified": true,
    "roles": ["ROLE_USER"],
    "permissions": ["READ_PRODUCTS"],
    "createdAt": "2024-01-01T00:00:00"
  }
}
```

---

### Update Profile

`PUT /api/v1/users/me`

**Request:**
```json
{
  "firstName": "Jonathan",
  "lastName": "Doe",
  "phoneNumber": "+1234567890",
  "avatarUrl": "https://example.com/avatar.jpg"
}
```

---

### Change Password

`PUT /api/v1/users/me/password`

**Request:**
```json
{
  "currentPassword": "SecurePass@123",
  "newPassword": "EvenMoreSecure@456"
}
```

---

### Delete Account

`DELETE /api/v1/users/me`

Permanently deletes the current user's account.

---

## Admin Endpoints

All endpoints require `Authorization: Bearer <accessToken>` with `ROLE_ADMIN` or `ROLE_SUPER_ADMIN`.

### List Users

`GET /api/v1/admin/users?page=0&size=20&sortBy=createdAt&sortDirection=DESC`

Returns paginated list of all users.

---

### Get User by ID

`GET /api/v1/admin/users/{id}`

---

### Update User Roles

`PUT /api/v1/admin/users/{id}/roles`

**Request:**
```json
{
  "roles": ["ROLE_USER", "ROLE_MODERATOR"]
}
```

---

### Lock/Unlock User

`PUT /api/v1/admin/users/{id}/lock`

Toggles the user's account lock status.

---

### Delete User

`DELETE /api/v1/admin/users/{id}`

---

### View Audit Logs

`GET /api/v1/admin/audit-logs?page=0&size=20`

Returns paginated audit logs.

---

## Error Responses

### Validation Error (400)

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/auth/register",
  "timestamp": "2024-01-01T00:00:00Z",
  "fieldErrors": [
    {
      "field": "password",
      "message": "Password must contain at least one uppercase, one lowercase, one digit, and one special character"
    }
  ]
}
```

### Unauthorized (401)

```json
{
  "status": 401,
  "error": "Unauthorized",
  "message": "Invalid email or password"
}
```

### Forbidden (403)

```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "You don't have permission to access this resource"
}
```

### Rate Limited (429)

```json
{
  "status": 429,
  "error": "Too Many Requests",
  "message": "Rate limit exceeded. Please try again later."
}
```
