# File manifest

Everything below is relative to the project root. Extract the ZIP directly into your existing project root (see README, section "Upgrading from the generated skeleton", for deleting the two legacy `customer_support_api` folders).

Total files: 66

| File | Purpose |
|---|---|
| `.env.example` | Environment template (no real secrets): JWT, DB, seed admin/demo, tuning |
| `.gitattributes` | Original file (unchanged) |
| `.gitignore` | Original ignore rules + .env, .env.*, data/, *.log |
| `.mvn/wrapper/maven-wrapper.properties` | Original Maven wrapper config (unchanged) |
| `HELP.md` | Original Spring Initializr help file (unchanged) |
| `README.md` | Setup, run/test commands, configuration, architecture, auth flow, assumptions, limitations, production improvement, AI disclosure |
| `docker-compose.yml` | Local MySQL 8.4 driven by .env values |
| `docs/API.md` | API reference, error codes, and Flutter integration guide (token expiry, pagination, errors, retries) |
| `docs/openapi.yaml` | OpenAPI 3.0 specification of all endpoints with examples |
| `mvnw` | Original Maven wrapper script (unchanged) |
| `mvnw.cmd` | Original Maven wrapper script for Windows (unchanged) |
| `pom.xml` | Maven build: Spring Boot 4.2.0, Java 21; original deps kept + webmvc, oauth2-resource-server (JWT), Flyway, H2, test starters |
| `postman/CustomerSupportAPI.postman_collection.json` | Postman collection: 29 requests with assertions and example responses |
| `postman/CustomerSupportAPI.postman_environment.json` | Postman environment (baseUrl, adminEmail, adminPassword - empty) |
| `src/main/java/com/homesbuilding/customersupport/CustomerSupportApiApplication.java` | Spring Boot entry point |
| `src/main/java/com/homesbuilding/customersupport/config/JwtConfig.java` | HS256 JWT encoder/decoder beans; rejects weak secrets; zero clock skew + issuer validation |
| `src/main/java/com/homesbuilding/customersupport/config/JwtProperties.java` | Typed app.jwt.* settings |
| `src/main/java/com/homesbuilding/customersupport/config/SecurityConfig.java` | Stateless security filter chain, route rules, ADMIN-only status endpoint, BCrypt PasswordEncoder |
| `src/main/java/com/homesbuilding/customersupport/config/SeedProperties.java` | Typed app.seed.* settings (admin + demo) |
| `src/main/java/com/homesbuilding/customersupport/controller/AuthController.java` | POST /auth/register, POST /auth/login |
| `src/main/java/com/homesbuilding/customersupport/controller/TicketController.java` | Ticket create/list/get/status-update endpoints |
| `src/main/java/com/homesbuilding/customersupport/controller/UserController.java` | GET /me |
| `src/main/java/com/homesbuilding/customersupport/domain/Role.java` | USER / ADMIN enum |
| `src/main/java/com/homesbuilding/customersupport/domain/Ticket.java` | Ticket JPA entity (owner relation, optimistic lock, timestamps) |
| `src/main/java/com/homesbuilding/customersupport/domain/TicketStatus.java` | OPEN/IN_PROGRESS/RESOLVED enum with transition rules and parsing |
| `src/main/java/com/homesbuilding/customersupport/domain/User.java` | User JPA entity |
| `src/main/java/com/homesbuilding/customersupport/dto/ApiError.java` | Standard error body (+ Jackson-free JSON for security filters) |
| `src/main/java/com/homesbuilding/customersupport/dto/CreateTicketRequest.java` | Create-ticket request with length validation |
| `src/main/java/com/homesbuilding/customersupport/dto/FieldIssue.java` | Per-field validation detail |
| `src/main/java/com/homesbuilding/customersupport/dto/LoginRequest.java` | Login request |
| `src/main/java/com/homesbuilding/customersupport/dto/LoginResponse.java` | Login response: token, type, expiresIn, expiresAt, user |
| `src/main/java/com/homesbuilding/customersupport/dto/PageResponse.java` | Pagination envelope |
| `src/main/java/com/homesbuilding/customersupport/dto/RegisterRequest.java` | Register request with validation (no role field) |
| `src/main/java/com/homesbuilding/customersupport/dto/TicketResponse.java` | Ticket response |
| `src/main/java/com/homesbuilding/customersupport/dto/UpdateTicketStatusRequest.java` | Status-update request |
| `src/main/java/com/homesbuilding/customersupport/dto/UserResponse.java` | Public user view (no password data) |
| `src/main/java/com/homesbuilding/customersupport/exception/ApiException.java` | Business exception with error code and details |
| `src/main/java/com/homesbuilding/customersupport/exception/ErrorCode.java` | Machine-readable error codes mapped to HTTP statuses |
| `src/main/java/com/homesbuilding/customersupport/exception/GlobalExceptionHandler.java` | Maps all MVC failures to the standard error body; hides stack traces |
| `src/main/java/com/homesbuilding/customersupport/repository/TicketRepository.java` | Ticket derived queries with owner fetch (own/all, status filter, paging) |
| `src/main/java/com/homesbuilding/customersupport/repository/UserRepository.java` | User queries (by email) |
| `src/main/java/com/homesbuilding/customersupport/security/AuthenticatedUser.java` | Authenticated principal (id, email, role) |
| `src/main/java/com/homesbuilding/customersupport/security/IssuedToken.java` | Signed token + expiry |
| `src/main/java/com/homesbuilding/customersupport/security/JwtUserAuthenticator.java` | Loads the user behind a valid JWT; rejects deleted users |
| `src/main/java/com/homesbuilding/customersupport/security/RestAccessDeniedHandler.java` | 403 JSON response |
| `src/main/java/com/homesbuilding/customersupport/security/RestAuthenticationEntryPoint.java` | 401 JSON response (AUTHENTICATION_REQUIRED / TOKEN_EXPIRED / INVALID_TOKEN) |
| `src/main/java/com/homesbuilding/customersupport/security/TokenService.java` | Issues JWT access tokens |
| `src/main/java/com/homesbuilding/customersupport/seed/AdminSeeder.java` | Creates the administrator from SEED_ADMIN_* at startup (idempotent) |
| `src/main/java/com/homesbuilding/customersupport/seed/DemoDataSeeder.java` | Optional two demo users with sample tickets |
| `src/main/java/com/homesbuilding/customersupport/service/AuthService.java` | Registration and login logic (hashing, duplicate handling, timing equalisation) |
| `src/main/java/com/homesbuilding/customersupport/service/TicketService.java` | Ticket rules: ownership, pagination validation, status transitions, admin checks |
| `src/main/java/com/homesbuilding/customersupport/service/UserService.java` | Profile lookup |
| `src/main/java/com/homesbuilding/customersupport/util/Text.java` | Trim/normalise/JSON-escape helpers |
| `src/main/resources/application-dev.properties` | dev profile: file-based H2 database for zero-setup local runs |
| `src/main/resources/application.properties` | Main configuration; every secret/host comes from environment variables |
| `src/main/resources/db/migration/V1__create_users_and_tickets.sql` | Flyway migration: users and tickets tables, constraints, indexes |
| `src/test/java/com/homesbuilding/customersupport/CustomerSupportApiApplicationTests.java` | Context-loads smoke test |
| `src/test/java/com/homesbuilding/customersupport/auth/AuthApiTest.java` | Registration, login, /me, invalid/expired/forged tokens, error format |
| `src/test/java/com/homesbuilding/customersupport/domain/ApiErrorJsonTest.java` | Unit tests for hand-built error JSON escaping |
| `src/test/java/com/homesbuilding/customersupport/domain/TicketStatusTest.java` | Unit tests for transition rules |
| `src/test/java/com/homesbuilding/customersupport/seed/SeedingTest.java` | Seeded admin, idempotency, no admin via registration |
| `src/test/java/com/homesbuilding/customersupport/support/ApiTestSupport.java` | Shared MockMvc/JWT helpers for integration tests |
| `src/test/java/com/homesbuilding/customersupport/ticket/AdminStatusUpdateTest.java` | Admin-only status updates, valid lifecycle, invalid transitions, 403 for users |
| `src/test/java/com/homesbuilding/customersupport/ticket/TicketApiTest.java` | Create, list/filter/paginate, ownership and cross-user denial |
| `src/test/resources/application-test.properties` | Test profile: in-memory H2, low BCrypt cost, throw-away test-only credentials |
| `FILE_MANIFEST.md` | This list |

Not included on purpose: `.git/`, `target/`, `.env` (create from `.env.example`), `data/`.
