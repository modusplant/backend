# Communication Content Comment Policy

Policy that defines how the path of a comment is formed and assigned, which comment a reply comment can target, which
comment can be chosen, and how a deleted comment and a target comment that is no longer available are displayed.

Applies to the registration, update, deletion, and choice of a comment and the display of the comments of a post.

---

## Parent Document

- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-comment-term.md`
- `.claude/documents/term/data-deletion-term.md`

---

## 1. Comment Path

- **Comment identity**: A comment is identified by its post and its path.
- **Path value**: Each value of a comment path is an integer of 1 or greater that does not start with `0` (`1.20` is
  valid, `1.02` is not).
- **Maximum depth**: A comment path has a depth of 2 at most.
- **Parent of a 2-depth comment**: A 2-depth comment is registered only under an existing parent comment, even a
  deleted one.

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
  deleted, and was not written by a withdrawn member.
- **Update of a reply comment**: The author of a reply comment can update it even when its target comment was written by
  a withdrawn member.
- **Reply under a withdrawn member's root comment**: A 2-depth comment without a target comment can be registered under
  a root comment written by a withdrawn member.

---

## 4. Comment Display

- **Deletion type of a comment**: The comment list of a post tells whether each comment is deleted and, if so, its
  deletion type.
- **Deleted target comment**: A target comment counts as deleted when it is a deleted comment or is no longer stored.
- **Existence of a target comment**: A target comment is marked as not existing only when no target comment is stored,
  because the comment has no target comment or its target comment is no longer stored.
- **Nickname of a target comment's author**: A reply comment is displayed with the following value as the nickname of
  its target comment's author.
  - When the target comment counts as deleted: `삭제된 댓글`
  - When the target comment does not count as deleted and its author is a withdrawn member: `탈퇴한 사용자`
  - When the target comment does not count as deleted and its author is not a withdrawn member: the nickname of the
    author
- **Display of an unavailable target comment**: A reply comment whose target comment counts as deleted or was written
  by a withdrawn member is displayed with the path of the target comment as stored and with the following marks on the
  target comment.

| Target comment | Existence and author | Deletion |
|---|---|---|
| Deleted comment | Existing | Deleted, with its deletion type |
| No longer stored | Not existing | Deleted, without a deletion type |
| Written by a withdrawn member | Existing, and written by a withdrawn member | Deleted only when it counts as deleted |

---

## 5. Choice

- **Comment of a withdrawn member**: A comment written by a withdrawn member cannot be chosen, and a choice made before
  the withdrawal of its author is kept.

---

## 6. Comments of a Soft-Deleted Post

- **Closed comments**: Nobody can view, register, update, delete, or choose the comments of a soft-deleted post, cancel
  their choice, or add or cancel a like of them.
