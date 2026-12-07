---
paths:
  - "src/main/java/kr/modusplant/infrastructure/security/**"
---

# Security Infrastructure Conventions

## Parent Document

- `.claude/documents/tech-stack/open-authentication-implementation.md` — the session issuance, access-token blacklist,
  and filter chain integration shared with OAuth sessions (§3)

---

## 1. Package Structure

- `DefaultAuthProvider`, `DefaultUserDetailsService` — authenticate the normal login; `DefaultAuthProvider` is unrelated
  to the `AuthProvider` enum of social-login provider identifiers
- `DefaultAuthenticationEntryPoint` — answers an unauthenticated request
- `JwtAuthenticationFilter`, `EmailPasswordAuthenticationFilter`, `SecurityExceptionHandlingFilter` — the servlet
  filters inserted into the security filter chain
- `*Handler` — Spring Security callback handlers (login/logout success, failure, access-denied)
- `DefaultAuthToken`, `DefaultUserDetails` — the authentication token and principal
- `BusinessAuthenticationException` — root of the authentication exception hierarchy
- `SecurityAssertionUtils`, `SecurityLoggerUtils`, `SecurityResponseUtils` — helpers for authorization assertions,
  logging, and response writing

---

## 2. Directory Patterns

**Config**:
- A single `@Configuration` class assembles one `SecurityFilterChain` bean plus its supporting beans (password encoders,
  authentication manager, providers, handlers, filters, CORS source)

**Filter**:
- Extend `OncePerRequestFilter` for cross-cutting, always-run concerns (JWT parsing/verification, chain-wide exception
  translation), or `AbstractAuthenticationProcessingFilter` for a filter dedicated to intercepting one login endpoint
- Naming: `Jwt*Filter` for token-based components; plain descriptive `*Filter` otherwise (e.g.
  `EmailPasswordAuthenticationFilter`, `SecurityExceptionHandlingFilter`)

**Handler**:
- Naming mirrors the single Spring Security handler interface each implements (`*SuccessHandler`, `*FailureHandler`,
  `*LogoutHandler`)
- `WriteResponse*` prefix marks handlers that write a JSON body directly rather than redirecting

**Models**:
- `Default*` prefix marks the normal-login (non-social-login) principal/token implementations (`DefaultAuthToken`,
  `DefaultUserDetails`)
- Login request DTOs use a plain `*Request` suffix (e.g. `NormalLoginRequest`)

**Exception**:
- All extend `BusinessAuthenticationException`, so the login failure handler can tell a business failure from any other
  `AuthenticationException` (§3.2)
- Naming describes the specific business condition (`Banned*`, `Inactive*`, `DisabledByLinking*`, `BadCredential*`,
  `AccountState*`)

**Util**:
- Naming suffix `*Utils`

---

## 3. Workflow & Filter Chain

### 3.1 Chain Scope & Filter Order

`SecurityConfig.defaultChain` registers the single `SecurityFilterChain`, matched by `securityMatcher("/api/**")`. The
chain is stateless (no HTTP session), CSRF-disabled, and applies CORS through the
`@Qualifier("corsConfigurationSource")` bean.

A matched request passes through these filters in order:

| # | Filter | Role |
|---|---|---|
| 1 | `CorsFilter` | Applies the profile-specific CORS configuration |
| 2 | `SecurityExceptionHandlingFilter` | Wraps every downstream filter in a try/catch: `AuthenticationException` → `DefaultAuthenticationEntryPoint`; `BusinessException` → its error code; any other exception → `AUTHENTICATION_FAILED` |
| 3 | `LogoutFilter` | Matches `/api/auth/logout`; runs the logout handlers and ends the chain |
| 4 | `JwtAuthenticationFilter` | Authenticates any request carrying an `Authorization` header |
| 5 | `EmailPasswordAuthenticationFilter` | Matches `POST /api/auth/login`; performs normal login and ends the chain |
| 6 | `AnonymousAuthenticationFilter` | Sets an anonymous authentication when the security context is still empty |
| 7 | `ExceptionTranslationFilter` | Translates `AuthorizationFilter` denials into `DefaultAuthenticationEntryPoint` (anonymous caller) or `DefaultAccessDeniedHandler` (authenticated caller) |
| 8 | `AuthorizationFilter` | Applies the rules in §3.3 |

### 3.2 Request Paths

**Outside `/api/**`**
- Not matched by `securityMatcher`, so no filter of this chain runs.

**Login success**
- `SecurityExceptionHandlingFilter` → `LogoutFilter` (no match) → `JwtAuthenticationFilter` →
  `EmailPasswordAuthenticationFilter` → `AuthenticationManager` → `DefaultAuthProvider` → `DefaultUserDetailsService` →
  `WriteResponseLoginSuccessHandler`
- `EmailPasswordAuthenticationFilter` deserializes and validates `NormalLoginRequest`, then passes an unauthenticated
  `DefaultAuthToken` to the manager. `DefaultUserDetailsService` loads `DefaultUserDetails` by email;
  `DefaultAuthProvider` checks the password (BCrypt), the linked social provider, and the banned/active state, then
  returns an authenticated `DefaultAuthToken`.
- `WriteResponseLoginSuccessHandler` resolves the member's role, then issues a token pair through `TokenService` and
  updates the member's last login time in one transaction, so a login that fails on any of these steps neither stores
  the refresh token nor changes that time. The transaction commits before the response writing, because the written
  body stays in the response buffer and an exception after it would append the error body to the success body. The
  handler then writes the access token in the JSON body and the refresh token as a `Set-Cookie` header. The chain ends
  here.

**Login failure**
- `EmailPasswordAuthenticationFilter` → (`AuthenticationManager` → `DefaultAuthProvider` → `DefaultUserDetailsService`)
  → `WriteResponseLoginFailureHandler`
- Any `AuthenticationException` raised during the attempt or in `WriteResponseLoginSuccessHandler` reaches
  `WriteResponseLoginFailureHandler`, because `AbstractAuthenticationProcessingFilter` calls the success handler inside
  the same `try` as the attempt; the failure handler writes the error code of a `BusinessAuthenticationException` or
  `AUTHENTICATION_FAILED` otherwise:
  - Request body in `EmailPasswordAuthenticationFilter`: `AUTHENTICATION_FAILED` for a body that does not deserialize
    into `NormalLoginRequest`
  - Request validation in `EmailPasswordAuthenticationFilter`: `BAD_PASSWORD_FORMAT`, `BAD_EMAIL_FORMAT`, or
    `AUTHENTICATION_FAILED`
  - Lookup in `DefaultUserDetailsService`: `AccountStateException` (member auth or member not found)
  - Checks in `DefaultAuthProvider`: `BAD_PASSWORD`, `FORBIDDEN_GOOGLE_LINKED_ACCOUNT` /
    `FORBIDDEN_KAKAO_LINKED_ACCOUNT`, `BannedException`, `InactiveException`
  - Role lookup in `WriteResponseLoginSuccessHandler`: `NOT_FOUND_MEMBER_ROLE`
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
- Valid token: `JwtAuthenticationFilter` → … → `AuthorizationFilter` → controller. `JwtAuthenticationFilter` builds
  `DefaultUserDetails` from the token claims (subject UUID, nickname, role) and stores an authenticated
  `DefaultAuthToken` in the security context.
- Invalid token: `JwtAuthenticationFilter` → `SecurityExceptionHandlingFilter` → `DefaultAuthenticationEntryPoint`.
  `JwtAuthenticationFilter` raises `INVALID_TOKEN_FORMAT` for a header without the `Bearer ` prefix, `EXPIRED_TOKEN`
  for a token that fails validation, and `BLACKLISTED_TOKEN` for a blacklisted token, all as `BadCredentialException`.
  This applies to permit-all endpoints as well.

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

### 3.3 Authorization Rules

`AuthorizationFilter` evaluates these rules in order:
1. `/api/admin/**` → `hasAuthority('ADMIN')`
2. The permit-all map, keyed by `HttpMethod`: `SecurityConfig.PUBLIC_ENDPOINTS`, merged with
   `SecurityConfig.LOCAL_PUBLIC_ENDPOINTS` when the `local` profile is active
3. `anyRequest().authenticated()`

`SecurityExceptionHandlingFilter` and `ExceptionTranslationFilter` share `DefaultAuthenticationEntryPoint`; it and
`DefaultAccessDeniedHandler` both write a `DataResponse`.

Only failures that a client cannot cause are logged, at ERROR with the stack trace via
`SecurityLoggerUtils.logUnknownException`: a non-`BusinessAuthenticationException` in
`WriteResponseLoginFailureHandler`, and the "any other exception" branch of `SecurityExceptionHandlingFilter`.
