---
paths:
  - "src/main/java/kr/modusplant/domains/account/social/**"
---

# Main Domain Social Identity Details

## 1. Social Login

- A login continues when the ID token has no nickname, because the nickname only prefills the sign-up form.
- The completion of a linking rejects an account whose email differs from that of the temp token, because the email can
  change after the temp token is issued.
