# CommerceLab — Authentication and Authorization Design

Status: DESIGN DRAFT v1. No code exists yet. Implemented in Phase 8.
Related: API.md (endpoints), schema/identity.sql (tables), SRS.md (FR-1..4, NFR security).

---

## 1. Two questions every request must answer

| Question | Name | Example |
|---|---|---|
| Who are you? | **Authentication** | "This request comes from Priya." |
| What may you do? | **Authorization** | "Priya may view her orders, but not product stock." |

Authentication happens first and produces an identity. Authorization then
uses that identity (and its roles) to allow or refuse the action.

## 2. Passwords

- Stored only as a **BCrypt hash** in `users.password_hash`. Never plain text,
  never reversible encryption.
- BCrypt adds a random **salt** to each password automatically, so two users
  with the same password get different hashes, and precomputed "rainbow tables"
  are useless.
- BCrypt is deliberately **slow** (the cost factor, about 10-12). A thief with a
  stolen database can only guess a few passwords per second. Fast hashes like
  MD5 or SHA-256 alone are unsafe for passwords for exactly this reason.
- Password rules: minimum 10 characters, not in a short list of common
  passwords. Length matters more than forced symbols.
- Login never reveals whether the email or the password was wrong
  (`INVALID_CREDENTIALS` for both).

## 3. Sessions or tokens?

After login the server must recognise the user on later requests.

| Approach | How it works | Trade-off |
|---|---|---|
| **Server session** | Server remembers "session abc = Priya" in memory or a store. Client sends a session id cookie. | Easy to revoke. Needs shared storage once there are several servers, and ties every service to that store. |
| **Token (JWT)** | Server hands the client a signed token containing who they are. Server verifies the signature and stores nothing. | Hard to revoke before expiry. Needs no shared state. |

**Decision: JWT access tokens plus refresh tokens.** Reasons: our API is for
apps and tools (Postman, mobile, a future frontend), and our plan to move to
microservices later works naturally with tokens, because every service can
verify a signature without calling a central session store.

## 4. JWT in plain English

A JWT (JSON Web Token) is a string of three parts joined by dots:
`header.payload.signature`.

Think of it as a **signed wristband at a festival**: the staff can read what is
printed on it (payload), and they can tell it is genuine by the stamp
(signature), which nobody can forge without the secret stamp.

Payload (the "claims") for CommerceLab:

```json
{
  "sub": "7c1e4a52-9d0a-4d6e-8c43-2f1f0d3b9a10",
  "uid": 7,
  "roles": ["CUSTOMER"],
  "iat": 1763375400,
  "exp": 1763376300,
  "jti": "a91f..."
}
```

| Claim | Meaning |
|---|---|
| sub | Subject: the user's `public_id` (never shown in URLs or responses as an internal id) |
| uid | The internal `user_id`, readable only by the token holder. Used for ownership checks without a database lookup on every request. |
| roles | The user's roles at login time |
| iat / exp | Issued at / expires at (15 minutes later) |
| jti | Unique id of this token (useful for logs and an optional block-list) |

**Important:** a JWT is **signed, not encrypted**. Anyone holding it can read
the payload. So it never contains passwords, phone numbers, addresses or other
secrets.

**Signing method.** Decision: **HS256** (one shared secret) while we are a
single application. When we move to microservices (Phase 15) we switch to
**RS256** (a private key signs, public keys verify), so services can verify
tokens without being able to create them. The code change is small.

## 5. Access token and refresh token

The weakness of a stateless token is that you cannot take it back before it
expires. We reduce the damage with two tokens:

| | Access token | Refresh token |
|---|---|---|
| Purpose | Sent with every API request | Only used to get a new access token |
| Form | JWT | Random opaque string (not a JWT) |
| Lifetime | 15 minutes | 7 days |
| Stored on server | No | **Yes, as a hash** (`refresh_tokens` table) |
| If stolen | Usable for at most 15 minutes | Can be revoked, because the server knows it |

Why store only a **hash** of the refresh token: if the database leaks, the
attacker still cannot use the tokens. (Same idea as passwords.)

**Rotation.** Every refresh call returns a **new** refresh token and marks the
old one used. If an old, already-used token ever appears again, someone has
copied it. We then revoke the whole "family" of tokens for that login and the
user must log in again. This is called **reuse detection**.

## 6. Flows

### 6.1 Register
1. `POST /auth/register` with `accountType` (no roles field).
2. Server validates, hashes the password, saves `users` (PENDING_VERIFICATION),
   `user_details`, the role(s), and for business types a `business_accounts` row.
3. Server creates a one-time verification token and "sends" it (notification
   module; logged to console in development).
4. `POST /auth/verify-email` with the token sets `email_verified_at` and status
   ACTIVE.
5. Partner sellers also need admin approval before they can sell (FR-3).

### 6.2 Login
1. `POST /auth/login` with email and password.
2. Find the user by `lower(email)`. Missing user and wrong password both lead
   to `INVALID_CREDENTIALS`.
3. If `locked_until` is in the future: `ACCOUNT_LOCKED`.
4. If status is not ACTIVE: `ACCOUNT_NOT_ACTIVE`.
5. Compare password with the BCrypt hash.
   - Wrong: add 1 to `failed_login_count`. At 5 failures set `locked_until` =
     now + 15 minutes.
   - Right: reset the counter, set `last_login_at`.
6. Load roles from `user_roles`, create the access token, create a refresh token
   (store its hash, new family), return both.

### 6.3 Calling an API
1. Client sends `Authorization: Bearer <accessToken>`.
2. A **security filter** (a gate that runs before the controller) reads the
   header, checks the signature and expiry, and builds an "authenticated user"
   object with the roles from the token.
3. That object is stored in Spring's `SecurityContext` for the duration of this
   one request.
4. Authorization rules run (section 8). If they pass, the controller runs.
5. After the response, the context is cleared.

Result: no database lookup is needed to know who is calling, which is what makes
JWT fast and microservice-friendly.

### 6.4 Refresh
1. `POST /auth/refresh` with the refresh token.
2. Hash it, look it up. Unknown, expired or revoked: 401. Already used: revoke
   the family (reuse detection) and 401.
3. Otherwise mark it used, issue a new access token and a new refresh token in
   the same family.
4. The user's roles are read fresh from the database here, so role changes take
   effect within at most 15 minutes.

### 6.5 Logout
`POST /auth/logout` revokes the refresh token (and its family). The access token
still works until it expires (at most 15 minutes). This is the accepted cost of
stateless tokens. Immediate cut-off is handled in section 9.

### 6.6 Forgot and reset password
1. `POST /auth/forgot-password` with an email. The response is always the same
   ("if the email exists, we sent a link"), so the endpoint cannot be used to
   discover which emails are registered.
2. Server stores a one-time token (hashed, expires in 30 minutes) and sends it.
3. `POST /auth/reset-password` with token and new password. Token is marked
   used, the password hash is replaced, and **all refresh tokens of that user
   are revoked**.

## 7. Protecting the account

| Threat | Defence |
|---|---|
| Guessing passwords | Account lock after 5 failures, plus rate limiting on `/auth/login` per IP and per email (429) |
| Stolen database | BCrypt hashes, hashed refresh tokens, hashed OTPs |
| Stolen access token | Short life (15 minutes) |
| Stolen refresh token | Rotation and reuse detection |
| Learning which emails exist | Same message and same response for unknown email and wrong password, and for forgot-password |
| Weak passwords | Length rule and common-password check |
| Sending passwords in plain text | HTTPS only in any real deployment (Nginx terminates TLS in Phase 14) |

## 8. Authorization: three layers

1. **URL rules** (coarse): by prefix, in one central place.
   - `/auth/**`, `GET /products/**`, `GET /categories/**`: public
   - `/admin/**`: ADMIN
   - `/staff/**`: WAREHOUSE_STAFF, SUPPORT_AGENT, ADMIN
   - `/support/**`: SUPPORT_AGENT, ADMIN
   - `/driver/**`: DRIVER
   - `/reports/**`: ANALYST, ADMIN
   - everything else: any logged-in user
2. **Method rules** (precise): an annotation on the service or controller method,
   e.g. only ADMIN or WAREHOUSE_STAFF may create products. (`@PreAuthorize`.)
3. **Ownership checks** (data-level): code that checks the record belongs to the
   caller (an order's `user_id` equals the caller's id; a partner seller edits
   only products where `seller_business_id` is their business). This **cannot** be
   done by roles alone, because "CUSTOMER" does not say *which* customer. A
   missing ownership check is the classic broken-access-control bug.

**Default deny:** any endpoint we forget to list is blocked for everyone except
logged-in users, never open.

## 9. Staff accounts (employees, drivers, analysts, admins)

Your idea of a "hidden link" for staff is not a security measure, because links
can be found. The real protections:

1. **Staff accounts are created only by an ADMIN** (`POST /admin/users`). No
   signup path exists.
2. **Temporary password and forced change.** The admin sets a one-time password;
   the account has `must_change_password = true` and can do nothing except
   change its password until it does.
3. **Same login endpoint, stricter rules for staff roles:**
   - shorter access token lifetime for ADMIN (for example 5 minutes),
   - stronger lockout and logging,
   - **multi-factor authentication (MFA)** for ADMIN and ANALYST: after the
     password, a one-time code from an authenticator app. **Planned as a later
     addition**, not Release 1.
4. A separate staff URL or app is fine for convenience, but the server checks
   roles on every request regardless.
5. **Deactivation is immediate for new logins.** For an already-issued access
   token, the worst case is 15 minutes. If that is unacceptable for a role
   (say a fired admin), add a token block-list in Redis keyed by `jti` (Phase 9).
6. Every staff action that changes data is audited (FR-52).

## 10. Partner sellers and business members

- A user is linked to a business through `business_members`.
- A partner seller's token carries the role PARTNER_SELLER. Which business they
  act for is **not trusted from the token or the request**; the server looks it
  up from `business_members` and checks `approval_status = APPROVED`.
- A partner whose business is SUSPENDED loses seller actions immediately,
  because this is checked against the database on each seller call.

## 11. CSRF and CORS

- **CSRF** attacks abuse cookies that browsers send automatically. Our API uses
  an `Authorization` header that browsers do **not** add by themselves, so CSRF
  protection is switched off for this API. (If we ever put tokens in cookies,
  we must turn it back on.)
- **CORS** controls which websites may call the API from a browser. We configure
  an allow-list of origins when a frontend exists. Until then it is closed.

## 12. When we become microservices (Phase 15)

- An **API gateway** checks the JWT once at the edge. Services behind it
  re-verify using the public key and trust the `sub` and `roles` claims.
- A dedicated **auth/user service** issues tokens. Other services never see
  passwords.
- Switch signing from HS256 to RS256. The token format and the API do not change.

## 13. Decisions summary

| # | Decision | Alternative rejected |
|---|---|---|
| 1 | JWT access token (15 min) + opaque refresh token (7 days, hashed, rotated) | Server sessions |
| 2 | BCrypt for passwords | Plain, SHA-256, reversible encryption |
| 3 | HS256 now, RS256 at microservices | RS256 from day one (more key management for a beginner) |
| 4 | Roles inside the token, refreshed on every refresh | Look up roles from the database on every request |
| 5 | Same login endpoint for everyone; stricter rules by role | Separate staff login system |
| 6 | MFA for ADMIN and ANALYST later | MFA for everyone in Release 1 |
| 7 | CSRF off, CORS allow-list | Cookie-based tokens |
| 8 | Three authorization layers (URL, method, ownership) | Roles only |

## 14. New tables and columns this design needs

Added to `schema/identity.sql` and `DATABASE.md`:
- `users.must_change_password`
- `refresh_tokens`
- `verification_tokens` (email verification and password reset)

## 15. Known gaps

- MFA design (TOTP secrets table) is deferred.
- Rate limiting implementation (Phase 9 with Redis, or Phase 12 with Resilience4j).
- Exact lockout numbers and token lifetimes are starting values; they live in
  `application.yml` so they can change without code changes.
- Token block-list for instant revocation (Phase 9).
- OAuth2 / social login is not planned for now.
