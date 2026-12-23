# Account Access Control Policy

Policy that defines which members the server denies access because of their state, and how it decides whether a member
has admin authority.

Applies to the email-password login, the social login, the linking of a social account during a social login, the
reissue of tokens, the logout, and every request that carries an access token.

---

## 1. Member State

- **Login**: An email-password login or a social login of a withdrawn, banned, or inactive member is rejected.
- **Linking during a social login**: A social login does not start the linking of a social account to the account of a
  withdrawn, banned, or inactive member. The completion of a linking that has already started is rejected as well when
  the member is withdrawn, banned, or inactive by then.
- **Token reissue**: The reissue of an access token and a refresh token for a withdrawn, banned, or inactive member is
  rejected.
- **Request with an access token**: A request that carries the access token of a withdrawn, banned, or inactive member
  is rejected, even when the requested feature is open to users who are not logged in.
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
