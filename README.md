# Customer Support Ticket API

Spring Boot backend for a Flutter customer-support application. Registered users can raise and track support tickets, while administrators can review all tickets and manage their status throughout the ticket lifecycle.

**Technology Stack:** Java 21, Spring Boot 4.2.0, Maven, Spring Security, JWT, Spring Data JPA, Hibernate, Flyway, MySQL 8 and H2.

**Base Package:** `com.homesbuilding.customersupport`

**API Base Path:** `/api/v1`

For detailed API documentation and Flutter integration guidance, see [`docs/API.md`](docs/API.md). The OpenAPI specification is available at [`docs/openapi.yaml`](docs/openapi.yaml), and the Postman collection is available in [`postman/`](postman/).

---

## Contents

1. [Quick Start](#quick-start)
2. [Configuration](#configuration)
3. [Run, Test and Build](#run-test-and-build)
4. [API Summary](#api-summary)
5. [Architecture](#architecture)
6. [Request Lifecycle](#request-lifecycle)
7. [Authentication Flow](#authentication-flow)
8. [Assumptions and Design Decisions](#assumptions-and-design-decisions)
9. [Test Coverage](#test-coverage)
10. [Verification Status](#verification-status)
11. [Known Limitations](#known-limitations)
12. [Production Improvements](#production-improvements)
13. [Upgrading from the Generated Skeleton](#upgrading-from-the-generated-skeleton)
14. [AI Assistance Disclosure](#ai-assistance-disclosure)

---

## Quick Start

### Option A – H2 Database (No Database Installation Required)

The `dev` profile uses a file-based H2 database. This is the easiest way to run the application locally.

**1. Create your environment file:**

```bash
cp .env.example .env
```

**2. Configure the required values in `.env`:**

```env
JWT_SECRET=<generate-using-openssl-rand-base64-48>
SEED_ADMIN_EMAIL=admin@example.com
SEED_ADMIN_PASSWORD=<password-of-at-least-12-characters>
SEED_ADMIN_NAME=Support Admin
SEED_DEMO_ENABLED=false
```

Generate a secure JWT secret using:

```bash
openssl rand -base64 48
```

**3. Start the application:**

```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

The application will be available at:

```text
http://localhost:8080
```

The H2 database files are stored in `./data/`, which is excluded from Git. Data persists between application restarts.

### Option B – MySQL Database

The default profile uses MySQL.

**1. Create the environment file:**

```bash
cp .env.example .env
```

**2. Configure the following values in `.env`:**

```env
JWT_SECRET=<your-secure-jwt-secret>
DB_USERNAME=<database-username>
DB_PASSWORD=<database-password>
MYSQL_ROOT_PASSWORD=<mysql-root-password>

SEED_ADMIN_EMAIL=admin@example.com
SEED_ADMIN_PASSWORD=<password-of-at-least-12-characters>
SEED_ADMIN_NAME=Support Admin
```

**3. Start MySQL using Docker Compose:**

```bash
docker compose up -d
```

**4. Start the Spring Boot application:**

```bash
./mvnw spring-boot:run
```

Flyway automatically creates and manages the database schema using the migration files located in:

```text
src/main/resources/db/migration/
```

To use an existing MySQL server, create an empty UTF-8 database:

```sql
CREATE DATABASE customer_support
CHARACTER SET utf8mb4;
```

Then configure `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` in your environment.

### Try the API

After starting the application, log in using the administrator credentials configured in `.env`.

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@example.com",
    "password": "your-admin-password"
  }'
```

The response contains an access token that can be used for authenticated API requests.

Alternatively, import the Postman collection and environment from the `postman/` directory. Configure `adminEmail` and `adminPassword` in the Postman environment before running the collection.

---

## Configuration

The application reads environment variables and supports a local `.env` file in the working directory. The `.env` file is Git-ignored. Use `.env.example` as the configuration template.

| Variable | Required | Default | Description |
|---|---|---|---|
| `JWT_SECRET` | Yes | None | HMAC signing secret. Must contain at least 32 bytes. |
| `DB_URL` | Yes, except dev | None | MySQL JDBC connection URL. |
| `DB_USERNAME` | Yes, except dev | None | Database username. |
| `DB_PASSWORD` | Yes, except dev | None | Database password. |
| `JWT_ISSUER` | No | `customer-support-api` | JWT issuer claim. |
| `JWT_ACCESS_TOKEN_TTL` | No | `PT1H` | Access-token lifetime in ISO-8601 duration format. |
| `BCRYPT_STRENGTH` | No | `12` | BCrypt password-hashing strength. |
| `SEED_ADMIN_EMAIL` | No | Empty | Email address for the seeded administrator. |
| `SEED_ADMIN_PASSWORD` | No | Empty | Administrator password; minimum 12 characters. |
| `SEED_ADMIN_NAME` | No | `Support Admin` | Administrator display name. |
| `SEED_DEMO_ENABLED` | No | `false` | Enables optional demo data. |
| `SEED_DEMO_PASSWORD` | No | Empty | Password for demo accounts. |
| `PORT` | No | `8080` | Application HTTP port. |
| `SPRING_PROFILES_ACTIVE` | No | Default profile | Set to `dev` to use the H2 file database. |

Both `SEED_ADMIN_EMAIL` and `SEED_ADMIN_PASSWORD` must be configured to create an administrator account.

### Administrator and Demo Data Seeding

The application supports startup seeding.

- One administrator can be provisioned using the `SEED_ADMIN_*` configuration.
- Two optional demo users can be created using `SEED_DEMO_ENABLED=true`.
- Demo users are `alice.demo@example.com` and `bob.demo@example.com`.
- Both demo users use the configured `SEED_DEMO_PASSWORD`.
- Seeding is designed to be idempotent.
- Passwords are stored as BCrypt hashes and are never logged.
- If the configured administrator email belongs to an existing non-admin account, the seeder promotes that account to ADMIN and logs a warning.

Public registration can never create an administrator account.

---

## Run, Test and Build

### Start the application

```bash
./mvnw spring-boot:run
```

For the H2 development profile:

```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

### Run automated tests

```bash
./mvnw test
```

The test profile uses an in-memory H2 database in MySQL compatibility mode. It runs the same Flyway migration and uses test-only credentials.

Tests do not require an external MySQL installation.

### Run the complete verification

```bash
./mvnw clean verify
```

### Build the application

```bash
./mvnw -DskipTests package
```

The generated JAR is:

```text
target/customer-support-api-0.0.1-SNAPSHOT.jar
```

### Run the packaged JAR

```bash
java -jar target/customer-support-api-0.0.1-SNAPSHOT.jar
```

---

## API Summary

All endpoints are prefixed with `/api/v1`.

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/auth/register` | Public | Register a new customer. |
| POST | `/auth/login` | Public | Authenticate and receive a JWT. |
| GET | `/me` | Authenticated | Retrieve the current user's profile. |
| POST | `/tickets` | Authenticated | Create a support ticket. |
| GET | `/tickets` | Authenticated | Retrieve tickets belonging to the user; administrators can retrieve all tickets. |
| GET | `/tickets/{id}` | Owner or Admin | Retrieve an individual ticket. |
| PATCH | `/tickets/{id}/status` | Admin only | Update a ticket's status. |

### Ticket Status Lifecycle

The application supports the following status transitions:

```text
OPEN
  |
  v
IN_PROGRESS
  |
  v
RESOLVED
```

Invalid transitions are rejected with HTTP `409 Conflict`.

### Ticket Listing

The ticket listing endpoint supports:

- Status filtering using the `status` query parameter.
- Zero-based pagination using `page`.
- Page-size configuration using `size`.
- Maximum page size of 100.
- Newest-first ticket ordering.

Example:

```http
GET /api/v1/tickets?status=OPEN&page=0&size=10
```

### Authentication

Authenticated requests must include the JWT in the Authorization header:

```http
Authorization: Bearer <access-token>
```

### Error Response Format

API errors use a consistent JSON structure:

```json
{
  "timestamp": "2026-12-12T12:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/tickets",
  "details": []
}
```

Each error includes a machine-readable error code. The detailed API reference contains the supported error codes and response examples.

---

## Architecture

The application follows a layered architecture to separate HTTP handling, authentication, business logic and database operations.

### Project Structure

```text
src/main/java/com/homesbuilding/customersupport/
│
├── CustomerSupportApiApplication.java
│
├── config/
│   ├── SecurityConfig
│   ├── JwtConfig
│   ├── JwtProperties
│   └── SeedProperties
│
├── security/
│   ├── TokenService
│   ├── JwtUserAuthenticator
│   ├── RestAuthenticationEntryPoint
│   ├── RestAccessDeniedHandler
│   └── AuthenticatedUser
│
├── controller/
│   ├── AuthController
│   ├── UserController
│   └── TicketController
│
├── service/
│   ├── AuthService
│   ├── UserService
│   └── TicketService
│
├── repository/
│   ├── UserRepository
│   └── TicketRepository
│
├── domain/
│   ├── User
│   ├── Ticket
│   ├── Role
│   └── TicketStatus
│
├── dto/
│   ├── request/
│   ├── response/
│   ├── ApiError
│   └── PageResponse
│
├── exception/
│   ├── ApiException
│   ├── ErrorCode
│   └── GlobalExceptionHandler
│
├── seed/
│   ├── AdminSeeder
│   └── DemoDataSeeder
│
└── util/
    └── Text helpers

src/main/resources/
├── application.properties
├── application-dev.properties
└── db/
    └── migration/
        └── V1__create_users_and_tickets.sql

src/test/
├── Java integration tests
├── Java unit tests
└── resources/
    └── application-test.properties
```

### Layer Responsibilities

**Controller Layer**

- Handles HTTP requests and responses.
- Validates incoming request DTOs.
- Delegates business operations to services.
- Returns response DTOs with appropriate HTTP status codes.

**Service Layer**

- Contains business rules.
- Handles ticket ownership checks.
- Enforces role-based restrictions.
- Validates ticket status transitions.
- Applies pagination and filtering rules.

**Repository Layer**

- Uses Spring Data JPA.
- Handles database persistence and retrieval.
- Uses derived queries instead of manually constructed SQL queries.

**Domain Layer**

- Contains JPA entities and enums.
- Represents users, tickets, roles and ticket statuses.

**Security Layer**

- Issues and validates JWTs.
- Resolves authenticated users.
- Handles unauthorized and forbidden responses.

Entities are not returned directly from controllers. Response DTOs are used to prevent internal fields such as password hashes from being exposed.

---

## Request Lifecycle

For an authenticated ticket creation request, the application follows this flow:

1. The Flutter client sends a POST request to `/api/v1/tickets` with a Bearer JWT in the Authorization header.
2. Spring Security intercepts the request and validates the JWT signature, issuer and expiration.
3. `JwtUserAuthenticator` resolves the authenticated user from the database.
4. `TicketController` receives the request and delegates it to `TicketService`.
5. `TicketService` applies the business rules and associates the new ticket with the authenticated user.
6. `TicketRepository` persists the ticket through Spring Data JPA.
7. The controller returns the ticket response DTO with HTTP `201 Created`.

This separation keeps HTTP handling, authentication, business rules and persistence responsibilities independent.

---

## Authentication Flow

The application uses stateless JWT-based authentication.

### 1. User Registration

The client sends a registration request to:

```http
POST /api/v1/auth/register
```

The application:

- Validates the submitted name, email and password.
- Normalizes the email by trimming and converting it to lowercase.
- Hashes the password using BCrypt.
- Assigns the `USER` role.
- Saves the user in the database.

The registration endpoint does not accept a role from the client.

### 2. User Login

The client sends login credentials to:

```http
POST /api/v1/auth/login
```

The application verifies the password against the stored BCrypt hash.

On successful authentication, the application generates an HS256 JWT containing:

- `iss`: Token issuer.
- `sub`: User ID.
- `iat`: Token issue time.
- `exp`: Token expiration time.
- `jti`: Unique token identifier.
- `role`: User role claim.

The response includes the access token, token type, expiry information and user details.

### 3. JWT Validation

The client sends the token with subsequent authenticated requests:

```http
Authorization: Bearer <token>
```

Spring Security's resource-server filter validates:

- JWT signature.
- Issuer.
- Expiration.
- Configured clock-skew policy.

`JwtUserAuthenticator` loads the user from the database.

The application uses the current database role for authorization instead of blindly trusting the role claim inside the token. Deleted users are rejected.

### 4. Authorization

Authorization is enforced server-side.

- Authenticated customers can create tickets.
- Customers can retrieve their own tickets.
- Customers cannot access other users' tickets.
- Administrators can retrieve all tickets.
- Only administrators can update ticket statuses.

The status-update restriction is enforced through Spring Security and the service layer.

### 5. Error Handling

Authentication and authorization errors use consistent JSON responses.

- HTTP `401 Unauthorized` for missing or invalid authentication.
- HTTP `403 Forbidden` for authenticated users without the required permissions.
- HTTP `404 Not Found` when a customer attempts to retrieve another customer's ticket.

---

## Assumptions and Design Decisions

### Ticket Ownership

Cross-user ticket access returns `404 Not Found` instead of `403 Forbidden`.

This prevents users from discovering whether another customer's ticket ID exists.

### Ticket Status Transitions

Only the following transitions are allowed:

```text
OPEN -> IN_PROGRESS -> RESOLVED
```

Invalid transitions return HTTP `409 Conflict` with the error code `INVALID_STATUS_TRANSITION`.

Repeating the current status is also rejected. `RESOLVED` is a final status.

### Validation

Request validation failures return HTTP `400 Bad Request` with field-level details.

### Email Handling

- Emails are trimmed.
- Emails are converted to lowercase.
- A database unique constraint enforces uniqueness.
- Duplicate registration attempts return HTTP `409 Conflict`.

### Password Rules

- Password length is restricted to 8–72 characters.
- The BCrypt 72-byte limit is also checked in bytes.
- Passwords are never stored in plain text.

### Ticket Listing

- Tickets are ordered newest first.
- Pagination is zero-based.
- Maximum page size is 100.
- Customers see their own tickets.
- Administrators can see all tickets.

### Concurrent Updates

Ticket updates use optimistic locking through the JPA `@Version` field.

This helps prevent concurrent administrator updates from silently overwriting one another. Conflicting updates return HTTP `409 Conflict`.

### Database Schema Management

Flyway owns the database schema.

Hibernate schema auto-generation is disabled using:

```properties
spring.jpa.hibernate.ddl-auto=none
```

Database schema changes are managed through versioned Flyway migrations.

### Database Queries

Spring Data JPA derived queries are used for repository operations. User input is not concatenated into manually constructed SQL strings.

### Dependencies

The original generated skeleton's `spring-boot-starter-webservices` SOAP dependency and Lombok dependency were retained. Neither SOAP nor Lombok is used by the application's REST implementation. They can be removed during dependency cleanup.

---

## Test Coverage

The project includes automated unit and integration tests.

Integration tests use MockMvc through the Spring Security filter chain and an isolated H2 database.

| Test Class | Number of Tests |
|---|---:|
| AuthApiTest | 21 |
| AdminStatusUpdateTest | 10 |
| TicketApiTest | 15 |
| SeedingTest | 5 |
| CustomerSupportApiApplicationTests | 1 |
| ApiErrorJsonTest | 2 |
| TicketStatusTest | 5 |
| **Total** | **59** |

### Assessment Scenario Coverage

| Required Scenario | Test Coverage |
|---|---|
| Successful authentication | Valid login, JWT generation and authenticated profile access. |
| Invalid credentials | Wrong password and unknown email. |
| Missing or invalid token | Missing, malformed, expired and incorrectly signed tokens. |
| Cross-user access denial | Customers cannot access or list another customer's tickets. |
| Admin status updates | Administrators can move tickets through the complete lifecycle. |
| Invalid status transitions | Skipping, repeating and reversing transitions are rejected. |
| Role security | Customers cannot modify ticket status or register as administrators. |
| Validation | Invalid registration, ticket fields and pagination parameters. |
| Duplicate registration | Duplicate email returns HTTP 409. |
| Password security | Passwords are stored as BCrypt hashes. |
| Error handling | Consistent JSON responses without stack traces. |
| Administrator seeding | Seed creation, idempotency and login. |

---

## Verification Status

**Verification date:** 12 December 2026

The project was built and verified successfully in GitHub Codespaces.

### Automated Build and Tests

Command executed:

```bash
./mvnw clean verify
```

Result:

```text
Tests run: 59
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

The Maven build compiled the application, executed the automated tests and generated the application JAR.

### Manual API Verification

The main API workflows were also verified manually.

| Scenario | Result |
|---|---|
| Administrator login | PASS |
| Customer login | PASS |
| Second customer login | PASS |
| Create support ticket | PASS – HTTP 201 |
| List own tickets | PASS – HTTP 200 |
| Retrieve own ticket | PASS – HTTP 200 |
| Access another customer's ticket | PASS – HTTP 404 |
| Customer attempts status update | PASS – HTTP 403 |
| Administrator lists all tickets | PASS – HTTP 200 |
| Administrator updates status to IN_PROGRESS | PASS – HTTP 200 |
| Administrator updates status to RESOLVED | PASS – HTTP 200 |
| Invalid status transition | PASS – HTTP 409 |

**Result:** All manual API checks passed, and all 59 automated tests passed.

The Postman collection also contains 29 requests for additional API testing.

---

## Known Limitations

The following features are outside the current assessment scope:

- No refresh tokens. Users must log in again after access-token expiration.
- Access tokens cannot be revoked before expiry. Logout is client-side.
- No login rate limiting or account lockout.
- Ticket creation is not idempotent. Mobile retries can create duplicate tickets.
- No email verification.
- No password reset or password change endpoints.
- No ticket editing, deletion or comments.
- Administrator accounts are provisioned through startup seed configuration. There is no administrator management API.
- No CORS configuration is included because the primary client is a native Flutter mobile application.
- Spring's `/error` fallback handles failures outside MVC, such as certain database authentication failures. It does not expose stack traces or internal exception messages, but may not use the same custom JSON structure as the application's normal API error responses.

---

## Production Improvements

The first improvements I would prioritize for a production deployment are:

### 1. Refresh Token Rotation

Introduce short-lived access tokens (approximately 15 minutes) with rotating, server-side-revocable refresh tokens.

Refresh tokens should be stored as hashes and associated with individual devices.

This would support:

- Token revocation.
- Device-specific logout.
- Logout from all devices.
- Refresh-token reuse detection.

### 2. Login Protection

Introduce login rate limiting and account protection to reduce brute-force attempts.

A Redis-backed rate limiter could be used for distributed deployments.

### 3. Secure Secret Management

Move application secrets out of local environment files and into a dedicated secret-management service.

### 4. Signing Key Rotation

Introduce asymmetric JWT signing keys and key rotation using a JWT `kid` header.

### 5. Mobile Retry Protection

Introduce idempotency keys for ticket creation to prevent duplicate tickets when mobile clients retry failed requests.

---

## Upgrading from the Generated Skeleton

The original generated skeleton used the package:

```text
customer_support_api
```

The implementation uses:

```text
com.homesbuilding.customersupport
```

If extracting the submission over an existing skeleton, remove the legacy source folders so that only the intended application entry point remains:

```bash
rm -rf src/main/java/customer_support_api
rm -rf src/test/java/customer_support_api
```

The `pom.xml` excludes the legacy package from compilation if the old files are retained.

The Maven wrapper, `.gitattributes` and `.mvn/` configuration are retained from the generated skeleton. The `.gitignore` includes exclusions for local environment files, database data and build output.

---

## AI Assistance Disclosure

This implementation, including its application code, automated tests and documentation, was developed with the assistance of Anthropic's Claude AI model using the assessment brief and supplied project skeleton.

The submitter is responsible for reviewing, testing, understanding, explaining and modifying the implementation during the technical discussion.