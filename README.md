# RentVideo – Online Video Rental REST API

Spring Boot 3 · Spring Security (Basic Auth + role-based authorization) · Spring Data JPA · MySQL · BCrypt

## Prerequisites
- Java 17+, Maven 3.8+, MySQL 8 running locally

## Configure & run
Defaults are in `src/main/resources/application.properties` (DB `rentvideo` is auto-created).
Override with env vars: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

```bash
mvn spring-boot:run
mvn test        # uses in-memory H2, no MySQL required
```

## Endpoints

| Method | Path                | Access                | Description |
|--------|---------------------|-----------------------|-------------|
| POST   | /api/auth/register  | Public                | Register (role optional, default CUSTOMER) |
| GET    | /api/auth/login     | Basic Auth (any role) | Verify credentials, returns profile |
| GET    | /api/videos         | CUSTOMER, ADMIN       | List available videos (`?genre=` optional) |
| GET    | /api/videos/{id}    | CUSTOMER, ADMIN       | Get an available video |
| POST   | /api/videos         | ADMIN                 | Create video (available by default) |
| PUT    | /api/videos/{id}    | ADMIN                 | Update video |
| DELETE | /api/videos/{id}    | ADMIN                 | Delete video |

## Status codes
200 OK · 201 Created · 204 No Content · 400 validation/malformed body · 401 missing/invalid credentials ·
403 insufficient role · 404 entity not found · 409 duplicate email · 500 unexpected

## Try it
```bash
# register an admin and a customer
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"email":"admin@x.com","password":"admin123","firstName":"Ada","lastName":"Min","role":"ADMIN"}'
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"email":"cust@x.com","password":"cust123","firstName":"Cu","lastName":"Stomer"}'

# login
curl -u cust@x.com:cust123 localhost:8080/api/auth/login

# admin creates a video
curl -u admin@x.com:admin123 -X POST localhost:8080/api/videos -H "Content-Type: application/json" \
  -d '{"title":"Inception","director":"Christopher Nolan","genre":"Sci-Fi"}'

# customer browses
curl -u cust@x.com:cust123 localhost:8080/api/videos

# customer tries to delete -> 403
curl -u cust@x.com:cust123 -X DELETE localhost:8080/api/videos/1 -i
```

## Design notes
- Passwords are stored as BCrypt hashes and never returned in responses.
- Stateless sessions; every request to a private endpoint carries the Basic Auth header.
- Authorization rules are centralized in `SecurityConfig`; 401/403 are returned as JSON.
- `GlobalExceptionHandler` maps domain/validation errors to a uniform JSON error body.
- Registration lets callers pick the ADMIN role, as the spec requires. In production you'd restrict this.
