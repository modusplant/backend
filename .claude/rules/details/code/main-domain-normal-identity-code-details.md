---
paths:
  - "src/main/java/kr/modusplant/domains/account/normal/**"
---

# Main Domain Normal Identity Details

## 1. Email Change

The email change does not check that the ownership of the new email was verified. The verification is a separate API,
which a client calls before the email change.
