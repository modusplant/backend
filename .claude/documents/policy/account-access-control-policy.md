# Account Access Control Policy

Policy that defines which members the server denies access because of their state, how it decides whether a member has
admin authority, and which refresh tokens it no longer accepts.

Applies to the email-password login, the social login, the linking of a social account during a social login, the
reissue of tokens, the logout, and every request that carries an access token.

---

## 1. Member State

- **Active state**: The active state of a member is the final state of the account, meaning whether the member can log
  in, whereas a withdrawal and a ban are reasons for which the member cannot.
- **Login**: An email-password login or a social login of a banned or inactive member is rejected.
- **Login after a withdrawal**: A login with the email or the social account of a withdrawn member is handled as a login
  without an account, because a withdrawal deletes the login information of the member so that the same person can sign
  up again.
- **Start of a linking during a social login**: A social login does not start the linking of a social account to the
  account of a banned or inactive member.
- **Completion of a linking during a social login**: The completion of a linking that a social login has started is
  rejected when the member whose account is being linked becomes withdrawn, banned, or inactive after the start of the
  linking and before its completion.
- **Token reissue**: The reissue of an access token and a refresh token for a withdrawn, banned, or inactive member is
  rejected.
- **Request with an access token**: A request that carries the access token of a withdrawn, banned, or inactive member
  is rejected, even when the requested feature is open to users who are not logged in.
- **Token issued before a withdrawal**: An access token, a refresh token, or a token that completes a linking during a
  social login, issued to a member before the withdrawal, cannot be used for the account that a new sign-up creates with
  the same email, because these tokens belong to the withdrawn member and not to the email.
- **State change after a login**: A withdrawal, ban, or deactivation takes effect from the next request of the member,
  even when an access token issued earlier has not expired, because the server checks the stored state on every request
  that carries an access token.
- **Reported reason**: A rejection because of the state of a member reports one reason. When several apply, a
  withdrawal takes precedence over a ban, and a ban over inactivity.
- **Logout**: A logout is accepted whatever the state of the member.

---

## 2. Admin Authority

- **Stored role**: The role stored for a member, not the role written in the access token, decides whether the member
  can use a feature limited to admins, so a role change takes effect from the next request of the member.

---

## 3. Refresh Token

- **Refresh token rotation**: A reissue of tokens replaces the submitted refresh token with a new one, and the replaced
  refresh token cannot be used for another reissue, even when it has not expired.
