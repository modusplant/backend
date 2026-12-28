---
paths:
  - "src/main/java/kr/modusplant/infrastructure/security/**"
---

# Main Infra Security Details

## 1. Filter Order

A request that matches the `SecurityFilterChain` passes through these filters in order:

1. `CorsFilter`
2. `SecurityExceptionHandlingFilter`
3. `LogoutFilter`
4. `JwtAuthenticationFilter`
5. `EmailPasswordAuthenticationFilter`
6. `AnonymousAuthenticationFilter`
7. `ExceptionTranslationFilter`
8. `AuthorizationFilter`

- A logout ends at `LogoutFilter`, so its access token is not validated.
- `JwtAuthenticationFilter` runs before `AuthorizationFilter`, so an invalid access token is rejected on a permit-all
  endpoint as well.

---

## 2. Exception Propagation

- `AbstractAuthenticationProcessingFilter` calls the success handler inside the same `try` as the authentication
  attempt, so an `AuthenticationException` that `WriteResponseLoginSuccessHandler` throws reaches
  `WriteResponseLoginFailureHandler`, like the one of a failed attempt.
- Any other exception of a login propagates to `SecurityExceptionHandlingFilter` (e.g. `NotFoundEntityException`, which
  `TokenService` throws when the member row is absent).
- `ExceptionTranslationFilter` handles the `AccessDeniedException` that `AuthorizationFilter` throws:
  `DefaultAuthenticationEntryPoint` answers an anonymous caller, and `DefaultAccessDeniedHandler` an authenticated one.
- Exceptions thrown from controllers and below are handled by `GlobalExceptionHandler` before they reach the filters.
- Only failures that a client cannot cause are logged.

---

## 3. Login Response

`WriteResponseLoginSuccessHandler` commits its transaction before it writes the response, because the written body stays
in the response buffer, and an exception after it would append the error body to the success body.
