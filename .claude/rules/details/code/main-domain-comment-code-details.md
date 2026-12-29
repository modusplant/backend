---
paths:
  - "src/main/java/kr/modusplant/domains/comment/**"
---

# Main Domain Comment Details

## Parent Document

- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-comment-term.md`
- `.claude/documents/term/data-deletion-term.md`

---

## 1. Path Reservation

- `CommentRegisterRollbackEvent`, which has the idempotency marker of the request removed on a rollback, is published
  before the reservation, because a reservation can fail after it sets the marker.
- The idempotency marker is removed synchronously on a rollback, because a retry sent right after the failure response
  would otherwise find the marker and end as a duplicate request without saving the comment.
- A missing counter of the sibling comment order in Redis is set to the largest order stored in the DB before `INCR`.

---

## 2. Post Deletion

- The bulk soft deletion of the comments of a soft-deleted post also updates `updated_at`, because the HTTP cache of a
  comment list depends on it.
- A comment registered concurrently with the deletion can miss the bulk soft deletion, so the queries of the comments
  written by a member also check that the post is not soft-deleted.

---

## 3. HTTP Cache

The ETag and the last-modified time of the comments of a post reflect the latest withdrawal time among the authors of
the comments.
