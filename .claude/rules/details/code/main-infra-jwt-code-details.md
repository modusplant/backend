---
paths:
  - "src/main/java/kr/modusplant/infrastructure/jwt/**"
---

# Main Infra JWT Details

## Parent Document

- `.claude/documents/term/data-member-term.md`
- `.claude/documents/policy/account-access-control-policy.md`
- `.claude/documents/tech-stack/open-authentication-implementation.md`

---

## 1. Package Structure

- `TokenService` — issues, reissues, and removes token pairs, and blacklists access tokens
- `JwtTokenProvider` — signs and verifies every token of the application
- `JwtCookieProvider` — builds the cookies that carry tokens

---

## 2. Token Type

- Every token that `JwtTokenProvider` signs carries a `typ` header naming its kind, and every read of a token names the
  kind it expects.
- A token whose `typ` differs from the expected kind, or that has none, is rejected before any of its claims is read,
  so a token of one kind is never accepted in place of another, although all kinds share the signing key, issuer, and
  audience.

---

## 3. Token Pair Issuance

- A login issues a token pair: an access token, returned in the JSON body, and a refresh token, in an `HttpOnly`
  cookie.
- A social login and an email-password login issue token pairs of the same format, signing key, issuer, and audience.
- On a reissue of a token pair, `TokenService` checks the member state before it looks up the stored refresh token and
  the member auth information. A withdrawal deletes both, so an earlier lookup would report a missing token instead
  of the withdrawal.

---

## 4. Temp Token

- The `sub` of a temp token is the provider ID, and its other claims are `email`, `providerId`,
  `socialProvider`, and `socialAccessToken`. Only the temp token of a pending linking also has `memberUuid`, the member
  ID of the account to link.
- It lasts 30 minutes, in a cookie that is `HttpOnly`, `Secure`, and `SameSite=Lax` and is limited to
  `Path=/api/v1/auth`.

---

## 5. Access Token Blacklist

- A blacklisted access token is kept in Redis under its SHA-256 hash for its remaining lifetime, and an already expired
  one is not stored.
- `JwtAuthenticationFilter` checks the blacklist on every request that carries an access token, whichever login issued
  the access token.
- A task handled asynchronously after the commit blacklists the access token of a withdrawn member; a failure is only
  logged.
