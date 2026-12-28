---
paths:
  - "src/main/java/kr/modusplant/domains/account/social/**"
---

# Main Domain Social Identity Details

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/data-member-term.md`
- `.claude/documents/term/platform-page-term.md`
- `.claude/documents/policy/account-access-control-policy.md`
- `.claude/documents/policy/account-information-uniqueness-policy.md`
- `.claude/documents/policy/prohibited-word-policy.md`
- `.claude/documents/tech-stack/open-authentication-implementation.md`

---

## 1. Package Structure

- `GoogleAuthClient`, `KakaoAuthClient` — send one provider the request for an ID token and a provider access token, and
  the request to revoke that access token; `SocialAuthClientFactory` selects the client by provider
- `SocialIdentityTokenHelper` — issues the temp token of a pending sign-up or linking and reads it back
- `SocialEventListener` — revokes the provider access token of a withdrawn account after the withdrawal commits
- `LocalSocialIdentityRestController` — serves the social login, and the linking and unlinking from the account
  settings, to a frontend that runs locally

---

## 2. Social Login Workflow

`SocialIdentityController` runs the workflow and throws each of its rejections, except that `SocialCredentials` throws
the one for a missing or malformed provider ID.

1. The authorization code is sent to the provider, which returns an ID token and a provider access token. The login is
   rejected when the provider ID of the ID token is missing or malformed, and continues when its nickname is missing,
   because the nickname only prefills the sign-up form.
2. The account that holds the email of the ID token is looked up, and the login continues by what is found:
   - No account: a temp token is issued for a pending sign-up.
   - An account registered with an email and a password and not linked: when the member state denies access, the
     provider access token is revoked and the login is rejected; otherwise a temp token is issued for a pending
     linking.
   - An account registered through or linked to another provider: the provider access token is revoked, and the login
     is rejected.
   - An account registered through or linked to the same provider: the login is rejected when the provider ID of the
     ID token differs from the stored one or the member state denies access, and otherwise the last login time is
     updated and an access token and a refresh token are issued.
3. A pending sign-up or linking is completed or aborted with the temp token, so the user takes no further step to obtain
   another authorization code. The completion of a linking finds the account by the account ID in the temp token and
   rejects a temp token without one. It then checks the member state again and rejects an account whose email differs
   from that of the temp token, because both the state and the email can change after the temp token is issued.

Linking and unlinking from the account settings are a separate entry point, which requires an access token instead of a
temp token.

---

## 3. Sign-Up Completion Workflow

`SocialIdentityController` runs the workflow and throws each of its rejections, except that `NicknameValidator` throws
the one for a prohibited word.

1. The email of the temp token is checked for duplicates.
2. The nickname is checked for prohibited words and then for duplicates.
3. The agreed terms are built from the submitted term versions.
4. The introduction is masked, and the member, its member auth information, its profile, and its agreed terms are
   saved.

---

## 4. Redirect URI

- A client sends the `local-redirect-uri` of its provider when the caller marks the authorization code as issued to a
  frontend that runs locally and the property is set, and the `redirect-uri` otherwise.
- Among the REST controllers of this domain, only `LocalSocialIdentityRestController` marks the code so.
