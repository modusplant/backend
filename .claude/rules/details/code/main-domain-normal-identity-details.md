---
paths:
  - "src/main/java/kr/modusplant/domains/account/normal/**"
---

# Main Domain Normal Identity Details

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/data-member-term.md`
- `.claude/documents/policy/account-credential-modification-policy.md`
- `.claude/documents/policy/prohibited-word-policy.md`

---

## 1. Sign-Up Workflow

`NormalIdentityController` runs the workflow and throws each of its rejections, except that `NicknameValidator` throws
the one for a prohibited word.

1. The account that holds the submitted email is looked up. When one exists, the sign-up is rejected with a conflict
   error that tells how the email is registered: with an email and a password (linked to a provider or not), through
   Google, or through Kakao.
2. The nickname is checked for prohibited words and then for duplicates, and a nickname that contains a prohibited word
   or is already in use is rejected.
3. The member, its member auth information with the hashed password, its agreed terms, and its profile are saved.

---

## 2. Credential Modification Workflow

The account to modify is the one whose member ID is in the request path. `SecurityAssertionUtils` rejects the request
when that ID differs from the member ID of the authenticated caller.

### 2.1 Email Change

1. The stored email of the account is looked up, and the lookup rejects a missing account.
2. The auth provider of the account is looked up, and an account other than a normal account is rejected.
3. A submitted current email that differs from the stored email is rejected.
4. A new email that an account already holds is rejected.
5. The email of the member auth information is updated to the new email.

The server verifies the ownership of the new email with an authentication code in a separate API, which a client calls
before the email change. The email change itself does not check that the verification took place.

### 2.2 Password Change

1. The existence of the account is checked, and a missing account is rejected.
2. The auth provider of the account is looked up, and an account other than a normal account is rejected.
3. The submitted current password is matched against the stored hash, and a mismatch is rejected.
4. The new password is hashed and stored in the member auth information.
