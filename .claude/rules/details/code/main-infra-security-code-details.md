---
paths:
  - "src/main/java/kr/modusplant/infrastructure/security/**"
---

# Main Infra Security Details

## Parent Document

- `.claude/documents/policy/account-access-control-policy.md`
- `.claude/rules/details/code/main-infra-jwt-code-details.md`

---

## 1. Package Structure

- `DefaultAuthProvider`, `DefaultUserDetailsService` — authenticate the email-password login; `DefaultAuthProvider` is
  unrelated to the `AuthProvider` enum of social-login provider identifiers
- `DefaultAuthenticationEntryPoint` — answers an unauthenticated request
- `JwtAuthenticationFilter`, `EmailPasswordAuthenticationFilter`, `SecurityExceptionHandlingFilter` — the servlet
  filters inserted into the security filter chain
- `*Handler` — Spring Security callback handlers (login/logout success, failure, access-denied)
- `DefaultAuthToken`, `DefaultUserDetails` — the authentication token and principal
- `BusinessAuthenticationException` — root of the authentication exception hierarchy
- `SecurityAssertionUtils`, `SecurityLoggerUtils`, `SecurityResponseUtils` — helpers for authorization assertions,
  logging, and response writing

---

## 2. Workflow & Filter Chain

### 2.1 Chain Scope & Filter Order

`SecurityConfig.defaultChain` registers the single `SecurityFilterChain`, matched by `securityMatcher("/api/**")`. The
chain is stateless (no HTTP session), CSRF-disabled, and applies CORS through the
`@Qualifier("corsConfigurationSource")` bean.

A matched request passes through these filters in order:

| # | Filter | Role |
|---|---|---|
| 1 | `CorsFilter` | Applies the profile-specific CORS configuration |
| 2 | `SecurityExceptionHandlingFilter` | Wraps every downstream filter in a try/catch: `AuthenticationException` → `DefaultAuthenticationEntryPoint`; `BusinessException` → its error code; any other exception → `GENERIC_ERROR` |
| 3 | `LogoutFilter` | Matches `/api/auth/logout`; runs the logout handlers and ends the chain |
| 4 | `JwtAuthenticationFilter` | Authenticates any request carrying an `Authorization` header |
| 5 | `EmailPasswordAuthenticationFilter` | Matches `POST /api/auth/login`; performs the email-password login and ends the chain |
| 6 | `AnonymousAuthenticationFilter` | Sets an anonymous authentication when the security context is still empty |
| 7 | `ExceptionTranslationFilter` | Catches the `AccessDeniedException` that the next filter, `AuthorizationFilter`, throws, and passes it to `DefaultAuthenticationEntryPoint` (anonymous caller) or `DefaultAccessDeniedHandler` (authenticated caller) |
| 8 | `AuthorizationFilter` | Applies the rules in §2.3 |

### 2.2 Request Paths

**Outside `/api/**`**
- Not matched by `securityMatcher`, so no filter of this chain runs.

**Login success**
- `SecurityExceptionHandlingFilter` → `LogoutFilter` (no match) → `JwtAuthenticationFilter` →
  `EmailPasswordAuthenticationFilter` → `AuthenticationManager` → `DefaultAuthProvider` → `DefaultUserDetailsService` →
  `WriteResponseLoginSuccessHandler`
- `EmailPasswordAuthenticationFilter` deserializes and validates `NormalLoginRequest`, then passes an unauthenticated
  `DefaultAuthToken` to the manager. `DefaultAuthProvider` loads `DefaultUserDetails` by email through
  `DefaultUserDetailsService`, checks the password (BCrypt), the linked social provider, and the
  member state in this order, then returns an authenticated `DefaultAuthToken`.
- `WriteResponseLoginSuccessHandler` resolves the member's role, then issues a token pair through `TokenService` and
  updates the member's last login time in one transaction. The transaction commits before the response writing, because
  the written body stays in the response buffer and an exception after it would append the error body to the success
  body. The handler then writes the access token in the JSON body and the refresh token as a `Set-Cookie` header. The
  chain ends here.

**Login failure**
- `EmailPasswordAuthenticationFilter` → (`AuthenticationManager` → `DefaultAuthProvider` → `DefaultUserDetailsService`)
  → `WriteResponseLoginFailureHandler`
- Any `AuthenticationException` raised while `EmailPasswordAuthenticationFilter` attempts the authentication (from
  deserializing the request body through the `AuthenticationManager` call) or in `WriteResponseLoginSuccessHandler`
  reaches `WriteResponseLoginFailureHandler`, because `AbstractAuthenticationProcessingFilter` calls the success handler
  inside the same `try` as that attempt; the failure handler writes the error code of a
  `BusinessAuthenticationException` or `GENERIC_ERROR` otherwise. These throw one:
  - `EmailPasswordAuthenticationFilter`, when it deserializes and validates the request body
  - `DefaultAuthProvider`, when it checks the password, the linked social provider, and the
    member state
  - `DefaultUserDetailsService`, when `DefaultAuthProvider` looks up the member through it before those checks
  - `WriteResponseLoginSuccessHandler`, when it looks up the role of the member
- Exceptions that are not `AuthenticationException` propagate to `SecurityExceptionHandlingFilter` instead (e.g.
  `NotFoundEntityException` with `NOT_FOUND_MEMBER`, which `TokenService` throws during the token issuance in
  `WriteResponseLoginSuccessHandler` when the member row is absent).

**Logout**
- `SecurityExceptionHandlingFilter` → `LogoutFilter` → `JwtClearingLogoutHandler` → `WriteResponseLogoutSuccessHandler`
- `LogoutFilter` runs before `JwtAuthenticationFilter`, so the access token is not validated on this path;
  `JwtClearingLogoutHandler` reads the `refreshToken` cookie and the `Authorization` header directly, removes the
  refresh token, and blacklists the access token. `WriteResponseLogoutSuccessHandler` writes a success body. The chain
  ends here.
- `JwtClearingLogoutHandler` raises `BadCredentialException(BAD_CREDENTIALS)` for a missing cookie or header, and
  `BadCredentialException(INVALID_TOKEN_FORMAT)` for a header without the `Bearer ` prefix, before the refresh token is
  removed; both go → `SecurityExceptionHandlingFilter` → `DefaultAuthenticationEntryPoint`.

**Request with an `Authorization` header** (any other endpoint)
- Valid token: `JwtAuthenticationFilter` → … → `AuthorizationFilter` → controller. `JwtAuthenticationFilter` loads
  `DefaultUserDetails`, with the member state and the role, from the DB by the subject UUID of the token, checks the
  member state, and stores an authenticated `DefaultAuthToken` in the security context. The `roles` claim is not read.
- Invalid token: `JwtAuthenticationFilter` → `SecurityExceptionHandlingFilter`. This applies to permit-all endpoints
  as well.
  - `JwtAuthenticationFilter` checks the header in this order, and the first failed check ends the request:
    1. A header without the `Bearer ` prefix: `JwtAuthenticationFilter` raises `INVALID_TOKEN_FORMAT`.
    2. A token with a bad signature, a foreign issuer or audience, or a `typ` other than that of an access token:
       `JwtTokenProvider`, which `JwtAuthenticationFilter` calls to verify the token, raises `InvalidTokenException`
       with `CREDENTIAL_NOT_AUTHORIZED`.
    3. An expired token: `JwtTokenProvider` reports it to `JwtAuthenticationFilter` without an exception, and
       `JwtAuthenticationFilter` raises `EXPIRED_TOKEN`.
    4. A blacklisted token: `JwtAuthenticationFilter` raises `BLACKLISTED_TOKEN`.
    5. A token of a member without a stored row: `DefaultUserDetailsService`, which `JwtAuthenticationFilter` calls to
       look up the member, raises `NOT_FOUND_MEMBER`.
    6. A token of a member whose state denies access: `JwtAuthenticationFilter` raises `WITHDRAWN`, `BANNED`, or
       `INACTIVE`.
  - The error codes that `JwtAuthenticationFilter` and `DefaultUserDetailsService` raise are carried by subclasses of
    `BusinessAuthenticationException`, which `SecurityExceptionHandlingFilter` passes on to
    `DefaultAuthenticationEntryPoint`; `SecurityExceptionHandlingFilter`
    writes the error code of `InvalidTokenException` itself.

**No token, permit-all endpoint**
- `JwtAuthenticationFilter` (skipped) → `AnonymousAuthenticationFilter` → `AuthorizationFilter` (permits) → controller.

**No token, protected endpoint**
- `AnonymousAuthenticationFilter` → `AuthorizationFilter` (denies) → `ExceptionTranslationFilter` →
  `DefaultAuthenticationEntryPoint`, which writes `AUTHENTICATION_FAILED`.

**Authenticated caller without `ADMIN` on `/api/admin/**`**
- `JwtAuthenticationFilter` → `AuthorizationFilter` (denies) → `ExceptionTranslationFilter` →
  `DefaultAccessDeniedHandler`, which writes `ACCESS_DENIED`.

**Exceptions after the chain**
- Exceptions thrown from controllers and below are handled by `GlobalExceptionHandler` (`infrastructure/advice`), not by
  the security handlers above.

### 2.3 Authorization Rules

`AuthorizationFilter` evaluates these rules in order, and the first rule that matches the request decides whether the
request is allowed:
1. `/api/admin/**` → `hasAuthority('ADMIN')`
2. A path pattern listed under the request's HTTP method in the permit-all map → `permitAll()`. The map, keyed by
   `HttpMethod`, is `SecurityConfig.PUBLIC_ENDPOINTS`, merged with `SecurityConfig.LOCAL_PUBLIC_ENDPOINTS` when the
   `local` profile is active.
3. `anyRequest().authenticated()`

`SecurityExceptionHandlingFilter` and `ExceptionTranslationFilter` share `DefaultAuthenticationEntryPoint`; it and
`DefaultAccessDeniedHandler` both write a `DataResponse`.

Only failures that a client cannot cause are logged, at ERROR with the stack trace via
`SecurityLoggerUtils.logUnknownException`: a non-`BusinessAuthenticationException` in
`WriteResponseLoginFailureHandler`, and the "any other exception" branch of `SecurityExceptionHandlingFilter`.
