# Open Authentication Implementation

How this project implements social login, linking, and unlinking with Kakao and Google as a client of the OAuth 2.0
authorization code grant (RFC 6749) and OpenID Connect (OIDC Core 1.0). The frontend and the backend each implement a
part of the client by hand, without the OAuth 2.0 client support of Spring Security.

Applies to social login and sign-up, the linking of an account to a social provider, its unlinking, and the
withdrawal of a member with a social account. The frontend parts describe another repository, so they may drift from it.

---

## Parent Document

- `.claude/documents/term/data-member-term.md`
- `.claude/documents/term/platform-page-term.md`

---

## 1. Roles (RFC 6749 §1.1)

**Implemented**:
- **Resource owner**: the end user, who grants consent on the provider's consent screen.
- **Client**: one client registration per provider, split across two tiers. The frontend sends the authorization request
  and hosts the redirection endpoint; the backend sends the token request and the revocation request.
- **Authorization server**: Kakao and Google.
- **Resource server**: the Kakao API server only, reached solely to unlink the app from the user's Kakao account.

---

## 2. Protocol Endpoints (RFC 6749 §3)

**Implemented**:

| Endpoint | Host | Caller |
|---|---|---|
| Authorization endpoint | `kauth.kakao.com/oauth/authorize`, `accounts.google.com/o/oauth2/v2/auth` | Frontend |
| Redirection endpoint | OAuth callback page `{origin}/oauth/{provider}/callback` | Provider, through the browser |
| Token endpoint | `kauth.kakao.com/oauth/token`, `oauth2.googleapis.com/token` | Backend |
| Revocation endpoint (RFC 7009) | `oauth2.googleapis.com/revoke` | Backend |
| Unlink API of Kakao, outside OAuth 2.0 | `kapi.kakao.com/v1/user/unlink` | Backend |

---

## 3. Authorization Request and Response (RFC 6749 §4.1.1, §4.1.2)

**Implemented**:
- **Authorization request**: the frontend builds the authorization URL itself and sends the browser there with a
  full-page redirect, without a provider SDK.
- **`redirect_uri`** (RFC 6749 §3.1.2): the frontend sends its configured `redirect_uri`. When none is configured, it
  builds one from the origin of the request URL and the path of the OAuth callback page.
- **`scope`** (RFC 6749 §3.3, OIDC Core §3.1.2.1): the frontend requests `openid email profile` from Google; `openid`
  makes Google issue the ID token that the backend depends on.
- **`state` as a carrier of intent**: the frontend encodes the user's intent (login, linking, unlinking, unlinking
  followed by withdrawal, or withdrawal) into `state` as Base64-encoded JSON.
- **Authorization response**: the provider redirects the browser to the OAuth callback page with `code` and `state`.
  The OAuth callback page decodes `state` to learn the user's intent, and assumes login when `state` is missing or
  cannot be decoded.
- **Authorization error response** (RFC 6749 §4.1.2.1): when the provider returns `error`, the OAuth callback page shows
  one general error message and moves the user to the login page, whatever the value of `error` and the user's intent.
- **Delivery of the `code` to the backend**: for login, linking, and unlinking, the OAuth callback page sends the
  `code` to the backend operation that matches the intent. For unlinking followed by withdrawal, it sends the `code` to
  the unlinking operation. For withdrawal alone, the OAuth callback page only stores the `code` in the browser, and the
  account settings page sends the stored `code` to the backend in the withdrawal request.

**Not implemented**:
- **`scope` for Kakao**: no `scope` is sent, so Kakao issues an ID token only while OpenID Connect is activated for the
  Kakao app.
- **`scope` check**: the backend does not check which scopes were granted.

---

## 4. Access Token Request (RFC 6749 §4.1.3)

**Implemented**:
- **Code exchange**: the backend exchanges the `code` at the token endpoint of the provider, server to server.
- **`redirect_uri` match**: the backend sends its configured `redirect_uri`, and the provider enforces that it equals
  the one of the authorization request. A `redirect_uri` contains the origin of the OAuth callback page, which is the
  developer's own machine (e.g. `http://localhost:3000`) for a frontend that runs locally and the deployed domain
  otherwise, so a separate `redirect_uri` can be configured for the local frontend.
- **Client authentication with Google** (RFC 6749 §2.3): `client_id` and `client_secret` are sent in the request body.
- **Fresh code per operation**: linking, unlinking, and withdrawal of a logged-in member each exchange a new `code`
  instead of reusing a provider access token or an ID token obtained earlier.

**Not implemented**:
- **Client authentication with Kakao** (RFC 6749 §2.3): only `client_id` is sent, without a client secret.

---

## 5. Access Token Response (RFC 6749 §5)

**Implemented**:
- **Successful response** (RFC 6749 §5.1): `access_token` and `id_token` are read.
- **Temp token**: while a social sign-up or linking is pending, the backend does not store the `access_token` but puts
  it into a temp token, a JWT that the backend, not the provider, issues and signs with its own private key. The browser
  holds the temp token in a cookie until the sign-up or linking is completed or aborted.
- **Error response** (RFC 6749 §5.2): `error` and `error_description` are read from a response with HTTP status 400,
  401, or 500, and the operation fails with the provider's `error`.

**Not implemented**:
- **Access token refresh** (RFC 6749 §6): no provider refresh token is stored or used.

---

## 6. ID Token (OIDC Core §2, §3.1.3.7, §5)

**Implemented**:
- **Claims**: the backend decodes the payload of the ID token and reads `sub`, `email`, and the nickname (`nickname`
  from Kakao, `name` from Google).
- **`sub` as the user identifier** (OIDC Core §5.7): `sub` is stored as the identifier of the user at the provider, and
  a login is rejected when it differs from the stored one.

**Not implemented**:
- **ID token validation** (OIDC Core §3.1.3.7): the signature, `iss`, `aud`, and `exp` are not verified.
- **`email_verified`** (OIDC Core §5.1): the claim is not checked.
- **`sub` comparison on unlinking and withdrawal** (OIDC Core §5.7): `sub` is not compared with the stored one.
  Unlinking compares only `email`, and withdrawal compares neither, so withdrawal accepts a `code` issued for another
  account at the same provider. The app is then disconnected from that other account, and the member's own account at
  the provider stays connected.
- **`sub` as the only lookup key** (OIDC Core §5.7): an existing account is looked up by `email`, and `sub` is compared
  only after the email matches, so the account is not found once the email changes at the provider.

---

## 7. Protected Resource Access (RFC 6750)

**Implemented**:
- **Bearer token in the `Authorization` header** (RFC 6750 §2.1): the provider access token is sent this way to the
  unlink API of Kakao.

---

## 8. Token Revocation (RFC 7009)

**Implemented**:
- **Google**: the provider access token is sent to the revocation endpoint.
- **Kakao**: no single token is revoked; the unlink API disconnects the app from the user's Kakao account instead.
- **Revoking operations**: the revocation with Google or the unlinking with Kakao takes place when the user aborts a
  pending sign-up or linking, logs in to a linked or social account through a provider other than that of the
  account, unlinks the account, or withdraws, and when a social login is rejected because the email belongs to a normal
  account whose member is banned or inactive, or because `sub` differs from the stored one.

---

## 9. Security Considerations

**Implemented**:
- **Explicit typing of the temp token** (RFC 8725 §3.11, §3.12): the temp token carries a `typ` of its own, so the
  backend, which signs every token it issues with the same key, issuer, and audience, rejects any other token where it
  expects a temp token, and a temp token where it expects any other token.

**Not implemented**:
- **Confidentiality of the access token** (RFC 6749 §10.3): the temp token is signed but not encrypted, so anyone
  who obtains its cookie can decode the provider access token.
- **CSRF protection by `state`** (RFC 6749 §10.12): `state` carries no signature or random value, and neither tier
  compares it with a stored one.
- **PKCE** (RFC 7636): neither tier sends `code_challenge` or `code_verifier`.
- **`nonce`** (OIDC Core §3.1.2.1): neither tier sends or checks it.
