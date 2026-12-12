# Customer Support Ticket API - Reference & Mobile Guide

Base URL (local): `http://localhost:8080/api/v1`
All request and response bodies are JSON (`Content-Type: application/json`). Timestamps are ISO-8601 UTC (`2026-12-12T10:15:30.123456Z`).
A machine-readable version of this document is in [`openapi.yaml`](openapi.yaml); a ready-to-run Postman collection is in [`../postman`](../postman).

## Endpoints

| Method & route | Auth | Success | Purpose |
|---|---|---|---|
| `POST /auth/register` | public | 201 | Create a USER account (never ADMIN) |
| `POST /auth/login` | public | 200 | Exchange credentials for a bearer token |
| `GET /me` | any user | 200 | Authenticated profile (no password data) |
| `POST /tickets` | any user | 201 | Create a ticket (status `OPEN`) |
| `GET /tickets` | any user | 200 | List own tickets (admin: all), filter + paginate |
| `GET /tickets/{id}` | owner or admin | 200 | Fetch one ticket |
| `PATCH /tickets/{id}/status` | admin only | 200 | Move ticket along `OPEN -> IN_PROGRESS -> RESOLVED` |

Authenticated calls send `Authorization: Bearer <accessToken>`.

---

## Authentication

### POST /auth/register
Request:
```json
{ "name": "Jane Doe", "email": "jane@example.com", "password": "Correct-Horse-9" }
```
Rules: `name` 2-100 chars; `email` valid format, max 254, stored lower-cased and unique (case-insensitive); `password` 8-72 chars (and at most 72 UTF-8 bytes - BCrypt limit). Any other property (e.g. `role`) is ignored.

`201 Created`:
```json
{ "id": 3, "name": "Jane Doe", "email": "jane@example.com", "role": "USER", "createdAt": "2026-12-12T10:15:30.123456Z" }
```
Errors: `400 VALIDATION_ERROR`, `409 EMAIL_ALREADY_EXISTS`.

### POST /auth/login
Request:
```json
{ "email": "jane@example.com", "password": "Correct-Horse-9" }
```
`200 OK`:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9....",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "expiresAt": "2026-12-12T11:15:30Z",
  "user": { "id": 3, "name": "Jane Doe", "email": "jane@example.com", "role": "USER", "createdAt": "2026-12-12T10:15:30.123456Z" }
}
```
Errors: `400 VALIDATION_ERROR`, `401 INVALID_CREDENTIALS` (same response for unknown email and wrong password).

### GET /me
`200 OK` - same shape as the `user` object above. Errors: `401`.

---

## Tickets

Ticket object:
```json
{
  "id": 12, "title": "Cannot log in", "description": "The login screen keeps showing a spinner.",
  "status": "OPEN", "ownerId": 3, "ownerName": "Jane Doe",
  "createdAt": "2026-12-12T10:20:00.000000Z", "updatedAt": "2026-12-12T10:20:00.000000Z"
}
```

### POST /tickets
```json
{ "title": "Cannot log in", "description": "The login screen keeps showing a spinner." }
```
`title` 3-150 chars, `description` 10-2000 chars (both trimmed). `status` and owner are never accepted from the client.
`201 Created` + `Location: /api/v1/tickets/12` + ticket body. Errors: `400`, `401`.

### GET /tickets
Query parameters:

| Param | Default | Rules |
|---|---|---|
| `status` | none | `OPEN`, `IN_PROGRESS` or `RESOLVED` (case-insensitive) |
| `page` | `0` | zero-based, `>= 0` |
| `size` | `20` | `1..100` |

Ordering is fixed: newest first. Regular users only ever see their own tickets; admins see everyone's.

`200 OK`:
```json
{
  "content": [ { "id": 12, "title": "Cannot log in", "...": "..." } ],
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1,
  "first": true, "last": true, "hasNext": false
}
```
Errors: `400 VALIDATION_ERROR` (bad page/size/status), `401`.

### GET /tickets/{id}
`200 OK` with the ticket. Errors: `401`; `404 TICKET_NOT_FOUND` when the ticket does not exist **or belongs to another user** (deliberately identical, so ids cannot be probed); `400` for a non-numeric id.

### PATCH /tickets/{id}/status  (admin only)
```json
{ "status": "IN_PROGRESS" }
```
Allowed transitions:

| From | To |
|---|---|
| `OPEN` | `IN_PROGRESS` |
| `IN_PROGRESS` | `RESOLVED` |
| `RESOLVED` | (final) |

`200 OK` with the updated ticket. Errors: `400 VALIDATION_ERROR` (missing/unknown status), `401`, `403 ACCESS_DENIED` (not an admin), `404 TICKET_NOT_FOUND`, `409 INVALID_STATUS_TRANSITION` (skipping, going backwards, or repeating a status), `409 CONCURRENT_MODIFICATION` (two admins raced; reload and retry).

---

## Error format

Every error - including 401/403 produced by the security layer - has this body:
```json
{
  "timestamp": "2026-12-12T10:25:00.123Z",
  "status": 409,
  "code": "INVALID_STATUS_TRANSITION",
  "message": "Cannot change ticket status from OPEN to RESOLVED",
  "path": "/api/v1/tickets/12/status",
  "details": [ { "field": "status", "message": "Allowed next status from OPEN: IN_PROGRESS" } ]
}
```
`code` is stable and meant for program logic; `message` is human-readable English and may change; `details` is empty unless there are per-field problems. Stack traces are never returned.

| HTTP | `code` values |
|---|---|
| 400 | `VALIDATION_ERROR`, `MALFORMED_REQUEST` |
| 401 | `AUTHENTICATION_REQUIRED`, `INVALID_CREDENTIALS`, `INVALID_TOKEN`, `TOKEN_EXPIRED` |
| 403 | `ACCESS_DENIED` |
| 404 | `TICKET_NOT_FOUND`, `NOT_FOUND` |
| 405 / 406 / 415 | `METHOD_NOT_ALLOWED`, `NOT_ACCEPTABLE`, `UNSUPPORTED_MEDIA_TYPE` |
| 409 | `EMAIL_ALREADY_EXISTS`, `INVALID_STATUS_TRANSITION`, `CONCURRENT_MODIFICATION`, `DATA_CONFLICT` |
| 500 | `INTERNAL_ERROR` |

---

## Guide for the Flutter developer

### Token lifetime and expiry
* Access tokens are JWTs (HS256) valid for `expiresIn` seconds (default 3600). There is **no refresh token**; when a token expires the user logs in again.
* Store `accessToken` in secure storage (`flutter_secure_storage`), never in plain shared preferences or logs.
* Keep `expiresAt`. Before a request, if `now >= expiresAt - 30s`, treat the session as expired and go to the login screen (or silently re-login if you stored credentials in secure storage).
* If a request returns `401` with `code == "TOKEN_EXPIRED"` or `"INVALID_TOKEN"`: clear the stored token and re-authenticate, then retry the original request **once**. `401 AUTHENTICATION_REQUIRED` means the header was missing - fix the client. `401 INVALID_CREDENTIALS` only comes from login: show "wrong email or password".
* A token for a deleted account is rejected as `INVALID_TOKEN`.

### Pagination
Request `GET /tickets?page=0&size=20`. Render `content`; while `hasNext` is `true`, request `page + 1` when the user scrolls near the end. Use `totalElements` for counts/badges. Pull-to-refresh simply reloads page `0`. Pages are zero-based and newest-first; a ticket created while scrolling can shift items between pages, so de-duplicate by `id`.

### Error handling
1. Always decode the error body and branch on `code`, not on the message text.
2. `400 VALIDATION_ERROR`: map each `details[].field` to the matching form field and show its `message`.
3. `401`: see token rules above. `403`: show "not allowed". `404`: show "not found" (also returned for other users' tickets).
4. `409 EMAIL_ALREADY_EXISTS`: offer "log in instead". `409 CONCURRENT_MODIFICATION`: reload then retry.
5. `5xx` / network failure: show a generic "try again" message; never show raw server text.

### Retries
* Safe to retry automatically (network error, timeout, 502/503/504): `GET` requests - use exponential backoff (e.g. 1s, 2s, 4s, max 3 attempts, plus jitter).
* Do **not** blindly retry `4xx` responses - they will fail the same way (the only exception is the single retry after re-authentication).
* `POST /tickets` is **not idempotent**: if the response was lost, a retry can create a duplicate. Disable the submit button while the request is in flight, and after a timeout reload `GET /tickets` to check whether the ticket was created before offering "try again".
* `PATCH /tickets/{id}/status` is safe to retry once: repeating an already-applied transition returns `409 INVALID_STATUS_TRANSITION`, which the client can treat as "already done" after refreshing the ticket.

### Minimal Dart example
```dart
import 'dart:convert';
import 'package:http/http.dart' as http;

class ApiException implements Exception {
  ApiException(this.status, this.code, this.message, this.details);
  final int status;
  final String code;
  final String message;
  final List<Map<String, dynamic>> details;
}

const baseUrl = 'http://10.0.2.2:8080/api/v1'; // Android emulator -> host machine

Future<Map<String, dynamic>> login(String email, String password) async {
  final res = await http.post(
    Uri.parse('$baseUrl/auth/login'),
    headers: {'Content-Type': 'application/json'},
    body: jsonEncode({'email': email, 'password': password}),
  );
  return _decode(res);
}

Future<Map<String, dynamic>> listTickets(String token, {int page = 0, String? status}) async {
  final uri = Uri.parse('$baseUrl/tickets').replace(queryParameters: {
    'page': '$page',
    'size': '20',
    if (status != null) 'status': status,
  });
  final res = await http.get(uri, headers: {'Authorization': 'Bearer $token'});
  return _decode(res);
}

Map<String, dynamic> _decode(http.Response res) {
  final body = jsonDecode(utf8.decode(res.bodyBytes)) as Map<String, dynamic>;
  if (res.statusCode >= 200 && res.statusCode < 300) return body;
  throw ApiException(
    res.statusCode,
    body['code'] as String? ?? 'UNKNOWN',
    body['message'] as String? ?? 'Unexpected error',
    ((body['details'] as List?) ?? const []).cast<Map<String, dynamic>>(),
  );
}
```
