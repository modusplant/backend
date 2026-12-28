# Account Information Uniqueness Policy

Policy that defines how the email of an account and the nickname of a member are kept from being used twice.

Applies to the sign-up with an email and a password, the social sign-up, the sending of an authentication code to an
email, the email change, the profile change, and the check of whether a nickname is already in use.

---

## Parent Document

- `.claude/documents/term/data-member-term.md`

---

## 1. Email

- **One account per email**: An email belongs to one account at most, whether a normal account, a linked
  account, or a social account.
- **Sign-up with a used email**: A sign-up is rejected when another account already holds the email.
- **Email change to a used email**: An email change is rejected when any account, including the member's own, already
  holds the new email.
- **Authentication code to a used email**: An authentication code that verifies the ownership of an email is not sent
  when any account already holds the email, no matter who requests the code.

---

## 2. Nickname

- **One member per nickname**: A nickname belongs to one member at most.
- **Sign-up with a used nickname**: A sign-up is rejected when another member already holds the nickname.
- **Profile change to a used nickname**: A profile change is rejected when another member already holds the nickname. A
  member can keep the current nickname in a profile change.
- **Nickname check**: Any user can check whether a nickname is already in use, without logging in.
