---
paths:
  - "src/main/java/kr/modusplant/domains/comment/**"
---

# Main Domain Comment Details

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-comment-term.md`
- `.claude/documents/term/data-deletion-term.md`
- `.claude/documents/policy/comment-policy.md`
- `.claude/documents/policy/member-information-lookup-policy.md`
- `.claude/documents/policy/prohibited-word-policy.md`
- `.claude/documents/policy/soft-and-hard-data-deletion-policy.md`

---

## 1. Package Structure

- `CommentEventListener` — removes the idempotency marker of a registration that is rolled back, and applies the
  deletion of a post to its comments and their Redis keys
- `CommentAdminEventListener` — deletes or restores a comment on a decision
- `CommentCacheRedisRepository` — detects a duplicate request and issues sibling comment orders

---

## 2. Write Workflow

**Register**:
1. The request values are converted to VOs.
2. The author's write permission within the post, the existence of the parent comment (for a 2-depth comment), and the
   target comment (when given) are validated.
3. The content is masked.
4. The comment path is reserved in Redis (§3); a duplicate request ends here.
5. The comment is saved with the masked content.
6. `CommentRegisterEvent` is published with the masked content, then `CommentProhibitedWordMatchInspectedEvent` when
   the inspection of the content found a match.

**Content update**: the caller is verified as the author of the comment before the content is masked and stored.
`CommentProhibitedWordMatchInspectedEvent` is then published.

---

## 3. Path Reservation

- A reservation sets the idempotency marker of the request, then issues the next sibling comment order as the last
  value of the path of the new comment.
- One counter per post and parent comment path issues the sibling comment orders; the root comments of a post share one.
  A missing counter starts from the largest sibling comment order stored in the DB, and each issue extends its lifetime
  to one hour.
- `CommentRegisterRollbackEvent`, which makes `CommentEventListener` remove the marker on a rollback, is published
  before the reservation, because a reservation can fail after it sets the marker.
- When the removal of the marker fails, `CommentCacheRedisRepository` stores the marker again with a lifetime of 5
  seconds. A Redis failure that makes this storing fail too is not handled, so the marker then expires 5 seconds after
  the reservation.

---

## 4. Decisions

- `CommentAdminEventListener` runs synchronously within the transaction of the decision.
- An approval sets `is_deleted_by_abuse_report` to `true` and `is_chosen` to `false`, and a dismissal sets
  `is_deleted_by_abuse_report` to `false`. Neither changes `is_deleted_softly`, which records a soft deletion, so a
  soft-deleted comment stays deleted after a dismissal.
- The comments of a soft-deleted post are handled as well, although every other request on them is rejected.

---

## 5. Post Deletion

On `PostDeleteEvent`, `CommentEventListener` acts at two times:
- Within the transaction of the deletion, it sets `is_deleted_softly` to `true` in one bulk update of all comments of
  the post, and updates `updated_at` as well, because the HTTP cache of a comment list depends on it.
- After the commit, it removes the sibling comment order counters and the idempotency markers of the post from Redis. A
  failed removal is only logged.

A comment registered concurrently with the deletion can miss the bulk update, so the queries of the comments written by
a member also check that the post is not soft-deleted.

---

## 6. HTTP Cache

The ETag and the last-modified time of the comments of a post reflect the latest withdrawal time among the authors of
the comments, because a withdrawal changes the displayed authors without updating any comment.

---

## 7. Target Comment Display

- Only the presence of a comment row at the stored path of the target comment decides whether the target comment is
  marked as existing. A soft deletion, a comment abuse-report deletion, and the withdrawal of the author all keep the
  row, so none changes the mark.
- The deletion mark tells apart the two cases of a target comment marked as not existing: it is set when the path of the
  target comment is stored but its row is not, which means that the target comment was hard-deleted, and unset when the
  comment has no target comment. The deletion type is null in both cases.
