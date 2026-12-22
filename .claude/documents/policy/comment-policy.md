# Communication Content Comment Policy

Policy that defines how the path of a comment is formed and assigned, which comment a reply comment can target, and how
a target comment that is no longer available is displayed.

Applies to the registration of a comment and the display of the comments of a post.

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
- **Available target comment**: A reply comment can be registered only when its target comment exists and is not
  soft-deleted.

---

## 4. Target Comment Display

- **Deleted target comment**: A target comment counts as deleted when it is soft-deleted or no longer stored.
- **Display of a deleted target comment**: A reply comment whose target comment counts as deleted is displayed without
  the nickname of the target comment's author, and with the path of the target comment as stored.
