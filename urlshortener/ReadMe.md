# URL Shortener — Distributed Backend System

A high-throughput URL shortening service built with **Spring Boot**, featuring Redis caching, PostgreSQL persistence, and JWT-based authentication.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Spring Boot 3.3.5 (Java 17) |
| Database | PostgreSQL 17 |
| Cache | Redis |
| Auth | JWT (JSON Web Tokens) |
| ORM | Hibernate / Spring Data JPA |

---

## Features

- **URL Shortening** — Generates unique 6-character Base62 short codes
- **Fast Redirects** — 302 redirect to original URL
- **Redis Caching** — Cache-aside pattern for O(1) key-value resolution
- **JWT Authentication** — Stateless auth with secure token lifecycle management
- **RBAC** — Role-based access control on protected endpoints
- **Input Validation** — Rejects malformed URLs with clean JSON error responses
- **Durable Storage** — PostgreSQL with optimized indexing and normalized schema

---

## Architecture

```
Client
  │
  ├── POST /auth/register   → Create user (BCrypt password hashing)
  ├── POST /auth/login      → Returns JWT token
  │
  ├── POST /api/shorten     → [Protected] Shorten URL → Save to PostgreSQL + Redis
  └── GET  /{shortCode}     → Check Redis → HIT: redirect instantly
                                          → MISS: query PostgreSQL → cache → redirect
```

---

## Getting Started

### Prerequisites

- Java 17
- PostgreSQL 17
- Redis

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/url-shortener.git
cd url-shortener
```

### 2. Set up PostgreSQL

```bash
psql -U postgres
CREATE DATABASE urlshortener;
\q
```

### 3. Configure `application.properties`

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/urlshortener?sslmode=disable
spring.datasource.username=postgres
spring.datasource.password=YOUR_PASSWORD
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.open-in-view=false

spring.data.redis.host=127.0.0.1
spring.data.redis.port=6379

jwt.secret=mySecretKey12345678901234567890123456789012
jwt.expiration=86400000
```

### 4. Run the app

```bash
./mvnw spring-boot:run
```

App starts at `http://localhost:8080`

---

## API Reference

### Register
```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"password123"}'
```
Response:
```json
{"message": "User registered successfully"}
```

### Login
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"password123"}'
```
Response:
```json
{"token": "eyJhbGciOiJIUzI1NiJ9..."}
```

### Shorten a URL (requires token)
```bash
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{"originalUrl":"https://github.com"}'
```
Response:
```json
{
  "shortCode": "aB3kR9",
  "shortUrl": "http://localhost:8080/aB3kR9"
}
```

### Redirect
```
GET http://localhost:8080/aB3kR9
→ 302 redirect to https://github.com
```

### Without token (protected)
```
POST /api/shorten (no Authorization header)
→ 403 Forbidden
```

---

## How Caching Works

```
First request (Cache MISS):
  GET /aB3kR9 → Redis (empty) → PostgreSQL → store in Redis → 302 redirect

Subsequent requests (Cache HIT):
  GET /aB3kR9 → Redis (found) → 302 redirect  ← no DB query
```

Cache TTL: **24 hours**

---

## Project Structure

```
src/main/java/com/urlshortener/urlshortener/
├── config/
│   ├── RedisConfig.java          # Redis template configuration
│   └── SecurityConfig.java       # JWT filter chain, RBAC rules
├── controller/
│   ├── AuthController.java       # /auth/register, /auth/login
│   └── UrlController.java        # /api/shorten, /{shortCode}
├── model/
│   ├── Url.java                  # URLs table entity
│   └── User.java                 # Users table entity
├── repository/
│   ├── UrlRepository.java        # JPA queries for URLs
│   └── UserRepository.java       # JPA queries for Users
├── security/
│   ├── JwtUtil.java              # Token generation & validation
│   └── JwtAuthFilter.java        # Per-request JWT verification
├── service/
│   └── UrlService.java           # Business logic + cache-aside
└── exception/
    └── GlobalExceptionHandler.java  # Clean JSON error responses
```

---

## Security

- Passwords hashed with **BCrypt**
- JWT signed with **HMAC-SHA256**
- Token expiry: **24 hours**
- Protected routes return **403** without valid token
- SSL disabled for local dev (`sslmode=disable`)

---

## Database Schema

```sql
-- URLs table
CREATE TABLE urls (
    id          BIGSERIAL PRIMARY KEY,
    short_code  VARCHAR UNIQUE NOT NULL,
    original_url VARCHAR NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    expires_at  TIMESTAMP
);

-- Users table
CREATE TABLE users (
    id       BIGSERIAL PRIMARY KEY,
    username VARCHAR UNIQUE NOT NULL,
    password VARCHAR NOT NULL,
    role     VARCHAR NOT NULL DEFAULT 'ROLE_USER'
);
```

> Tables are auto-created by Hibernate on startup (`ddl-auto=update`)