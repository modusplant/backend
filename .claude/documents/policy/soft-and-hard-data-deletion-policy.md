# Soft and Hard Data Deletion Policy

Policy that defines which delete type each kind of persisted data receives, what is archived, and which related data
each deletion removes.

Applies to every feature that deletes or restores stored data, including the files and cached data that belong to it. It
does not apply to data that the server keeps briefly only to control how it processes requests (e.g. a record for
detecting a duplicate request).

---

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Delete Types

- **Soft deletion**: A soft deletion keeps the data stored and records it as deleted.
- **Abuse-report deletion**: An abuse-report deletion keeps a comment stored and records it as deleted by the approval
  of an abuse report, separately from a soft deletion, because only an abuse-report deletion can be undone.
- **Hard deletion**: A hard deletion leaves nothing of the data in its place.
- **Delete type of each kind of data**: Data receives a delete type according to what deletes it.

| Data | Deleted by | Delete type |
|---|---|---|
| Post, whether published or a draft | Its author | Soft deletion |
| Post, whether published or a draft | An admin's approval of its abuse report | Hard deletion |
| Draft | The withdrawal of its author | Soft deletion |
| Comment | Its author | Soft deletion |
| Comment | The deletion of its post by the author of the post | Soft deletion |
| Comment | An admin's approval of its abuse report | Abuse-report deletion |
| Plant record | Any deletion | Soft deletion |
| Member | The withdrawal of the member | Soft deletion |
| Any other data | Any deletion | Hard deletion |

- **Comment with both delete types**: A comment that received both a soft deletion and an abuse-report deletion is
  reported as soft-deleted, because a dismissal of its abuse report does not restore it.
- **Withdrawn member**: A withdrawn member stays stored with the same identifier and is recorded as withdrawn, with the
  time of the withdrawal.

---

## 2. Archiving

| Deleted data | Archiving |
|---|---|
| Published post that the approval of an abuse report hard-deletes, even one that is already soft-deleted | Copied to an archive before the hard deletion, with the time of archiving |
| Soft-deleted data and the data related to it, whether the soft deletion keeps or removes the related data | Not archived at the soft deletion, because the soft-deleted data itself stays stored |
| Proposal or bug report | Copied to an archive before the hard deletion |
| Any other hard-deleted data, a draft included | Removed without a copy |

- **Archives after a member withdrawal**: A member withdrawal archives nothing, and keeps the archived posts and the
  archived proposal or bug reports of the member with the identifier of the member.

---

## 3. Hard Deletion

- **Post abuse-report approval**: Approving the abuse report of a post hard-deletes the post, even one that its author
  has already deleted, with its likes, bookmarks, abuse reports, dashboard row, auto abuse report, recently-viewed
  entries, and files.
- **Personal data deleted by a member withdrawal**: A member withdrawal deletes the nickname, profile, profile image,
  authentication information, refresh tokens, push notification tokens, bookmarks, received notifications, search
  history, and recently-viewed list of the member, so the same email and nickname can be used to sign up again.
- **Notifications caused by a withdrawn member**: A member withdrawal keeps the notifications that the member caused for
  other members, with the identifier of the member, but deletes the nickname of the member stored in them.
- **Data kept by a member withdrawal**: A member withdrawal keeps all other data of the member, with the identifier of
  the member, because other members and admins still use it (e.g. published posts, comments, likes, choices, abuse
  reports, proposal or bug reports) or because it records the member's use of the service (e.g. agreements to terms,
  plant records, the reason and opinion of the withdrawal). The files that the kept data refers to are kept with it.
- **Proposal or bug report removal**: Only a proposal or bug report that an admin has marked as checked can be removed,
  and its images are deleted with it.
- **Like count**: Cancelling a like decreases the like count of the post or comment by one, never below zero. A member
  withdrawal does not change a like count.

---

## 4. Soft Deletion, Abuse-Report Deletion, and Restoration

- **Comments of a deleted post**: When its author deletes a post, all comments of the post are soft-deleted with it,
  including the ones that have already received an abuse-report deletion.
- **Data kept with a soft-deleted post**: A soft-deleted post keeps its likes, bookmarks, abuse reports, dashboard row,
  auto abuse report, and files, so an admin can still review the post.
- **Drafts of a withdrawn member**: A member withdrawal soft-deletes the drafts of the member and keeps their related
  data and files.
- **Cached data of a soft-deleted post**: When its author deletes a post, the cached data of the post and its comments
  is removed, including the recently-viewed entries of the post, and the latest view count is kept with the post.
- **Requests on a soft-deleted post**: A soft-deleted post is treated as not existing by every request except an admin's
  review of abuse reports, so nobody, its author included, can view, update, or delete the post, or add or cancel a like
  or a bookmark of it.
- **Kept comment**: A soft-deleted comment or a comment with an abuse-report deletion stays stored with its content, and
  the comment list of its post still shows it as a deleted comment.
- **Comment abuse-report approval**: Approving the abuse report of a comment gives the comment an abuse-report deletion
  and cancels its choice, so another comment of the post can be chosen. The auto abuse report of the comment is kept.
- **Comment abuse-report dismissal**: Dismissing the abuse report of a comment undoes the abuse-report deletion of the
  comment.
- **Permanence of a soft deletion**: A soft-deleted post or comment is never restored.
- **Choice after restoration**: A restored comment whose choice an approval cancelled stays unchosen.

---

## 5. Counts and Queries

- **Lists and searches of posts**: Every list, count, and search of posts excludes soft-deleted posts, including the
  posts that a member wrote, liked, bookmarked, or recently viewed, and the drafts of a member.
- **Continuing a list of posts**: A user who loads a list of posts in parts can continue after the last post loaded,
  even when that post has been soft-deleted or hard-deleted in the meantime.
- **Comment count of a post**: The comment count of a post includes its deleted comments, whichever delete type they
  received.
- **Comments written by a member**: The list and the total of the comments written by a member exclude deleted comments,
  whichever delete type they received, and every comment of a soft-deleted post.
- **Post search by comment**: A search for posts by comment content ignores deleted comments, whichever delete type they
  received.
