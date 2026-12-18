# Comment Path and Reply Policy

Policy that defines how the position of a comment within a post is addressed and assigned, which comment a reply can
target, and how a reply target that is no longer available is displayed.

Applies to every flow of the `comment` domain that registers a comment or returns the comments of a post.

---

## 1. Comment Path

- A comment is identified by its post and its path: dot-separated sibling orders, each 1 or greater without leading
  zeros (`1`, `1.2`).
- The maximum depth is 2: a root comment (`1`) and a comment under a root comment (`1.2`).
- A depth-2 comment is registered only under an existing root comment, even a soft-deleted one.

---

## 2. Path Assignment

- The server assigns the last sibling order of a new comment, and the last one in the requested path is not used, so
  concurrent registrations under one parent never take the same path.
- The assigned sibling order is greater than that of every stored comment under the same parent.
- A registration whose post, requested path, and author equal those of a registration within the last hour is treated
  as a duplicate request: it succeeds without saving a comment.
- A registration that is rolled back does not count as an earlier registration, so the same request sent again is saved.

---

## 3. Reply Target

- A reply target is optional. With one, both the new comment and the reply target are depth-2 comments under the same
  root comment.
- The reply target exists and is not soft-deleted when the reply is registered.

---

## 4. Reply Target Display

- A reply target counts as deleted when it is soft-deleted, or when its row no longer exists because of a member
  withdrawal.
- The response of a reply whose target counts as deleted carries a null nickname for the target, and the path of the
  target as stored.
