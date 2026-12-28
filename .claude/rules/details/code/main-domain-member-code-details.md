---
paths:
  - "src/main/java/kr/modusplant/domains/member/**"
---

# Main Domain Member Details

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Decisions

The events of an approval and a dismissal are consumed synchronously within the transaction of the decision, so that
the decision and the state of the post or comment commit together.

---

## 2. Comment-Choice Cache

The Redis key that caches the path of the chosen comment of a post is deleted in three cases:
- A choice is rolled back, or an approval of a comment commits: only when the key holds the path of the comment
  concerned.
- The deletion of the post by its author commits: whichever path the key holds.

---

## 3. Withdrawal

- The effects outside the DB take effect asynchronously only after the commit, although their events and tasks are
  published within the transaction: the removal of the profile image from S3 and of the search history and
  recently-viewed list from Redis, the revocation of the provider access token, and the blacklisting of the access
  token.
- No `PostDeleteEvent` is published for the drafts that a withdrawal deletes, because a draft has no comments.
- A check constraint allows a null `nickname` in `site_member` only when `is_withdrawn` is `true`.
