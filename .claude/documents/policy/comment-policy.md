# Communication Content Comment Policy

Policy that defines how the path of a comment is formed and assigned, which comment a reply comment can target, which
comment can be chosen, and how a target comment that is no longer available is displayed.

Applies to the registration, update, and choice of a comment and the display of the comments of a post.

---

## Parent Document

- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Comment Path

- **Comment identity**: A comment is identified by its post and its path.
- **Path value**: Each value of a comment path is an integer of 1 or greater that does not start with `0` (`1.20` is
  valid, `1.02` is not).
- **Maximum depth**: A comment path has a depth of 2 at most.
- **Parent of a 2-depth comment**: A 2-depth comment is registered only under an existing parent comment, even a
  soft-deleted one.

---

## 2. Path Assignment

- **Order assigned by the server**: The server assigns the sibling comment order of a new comment and ignores the one in
  the requested path, so concurrent registrations of sibling comments never take the same path.
- **Increasing order**: The sibling comment order assigned to a new comment is greater than that of every stored sibling
  comment.
- **Duplicate request**: A registration sent within 5 seconds of a registration with the same post, requested path, and
  author succeeds without saving a comment. A duplicate request does not extend this period, so that a user can register
  the comment again soon after a failure ends.
- **Failed registration**: When a registration fails, the same request sent again is not treated as a duplicate
  request. As an exception, when the record of the failed registration cannot be removed, the same request is treated as
  a duplicate request until 5 seconds pass after the failed registration. While a cache server failure continues, this
  period can end earlier.

---

## 3. Target Comment

- **Optional target comment**: A 2-depth comment can be registered with or without a target comment.
- **Available target comment**: A reply comment can be registered only when its target comment exists, is not
  soft-deleted, and was not written by a withdrawn member.
- **Update of a reply comment**: A reply comment whose target comment was written by a withdrawn member cannot be
  updated.
- **Reply under a withdrawn member's root comment**: A 2-depth comment without a target comment can be registered under
  a root comment written by a withdrawn member.

---

## 4. Target Comment Display

- **Deleted target comment**: A target comment counts as deleted when it is soft-deleted or no longer stored.
- **Existence of a target comment**: A target comment is marked as not existing only when no target comment is stored,
  because the comment has no target comment or its target comment is no longer stored.
- **Display of a deleted target comment**: A reply comment whose target comment counts as deleted is displayed without
  the nickname of the target comment's author, and with the path of the target comment as stored.
- **Display of a withdrawn member's target comment**: A reply comment whose target comment was written by a withdrawn
  member is displayed without the nickname of the target comment's author, with the path of the target comment as
  stored, and with the target comment marked as existing and as written by a withdrawn member. The target comment is
  marked as deleted as well only when it counts as deleted.

---

## 5. Choice

- **Comment of a withdrawn member**: A comment written by a withdrawn member cannot be chosen, and a choice made before
  the withdrawal of its author is kept.
