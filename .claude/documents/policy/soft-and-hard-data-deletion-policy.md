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

- **Comment**: Deleting a comment soft-deletes it: the comment stays stored and is recorded as deleted.
- **Plant record**: Deleting a plant record soft-deletes it: the record stays stored and is recorded as deleted.
- **Other data**: Data other than a comment, a plant record, or a member is hard-deleted: nothing of it stays in its
  place.
- **Member**: A member withdrawal soft-deletes the member: the member stays stored with the same identifier and is
  recorded as withdrawn, with the time of the withdrawal.

---

## 2. Archiving

- **Archived post**: A published post is copied to an archive, with the time of archiving, before it is hard-deleted by
  its author or by the approval of an abuse report.
- **Archived proposal or bug report**: A proposal or bug report is copied to an archive before it is hard-deleted.
- **Data without an archive**: Hard-deleted data other than a published post or a proposal or bug report is removed
  without a copy, a draft included.
- **Archives after a member withdrawal**: A member withdrawal archives nothing, and keeps the archived posts and the
  archived proposal or bug reports of the member with the identifier of the member.

---

## 3. Hard Deletion

- **Post deletion**: Deleting a post also deletes its likes, bookmarks, abuse reports, dashboard row, auto abuse report,
  recently-viewed entries, and files.
- **Post abuse-report approval**: Approving the abuse report of a post deletes the post with all the related data that
  its author's deletion removes.
- **Drafts deleted by a member withdrawal**: A member withdrawal deletes the drafts of the member with their related
  data and files.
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

## 4. Soft Deletion and Restoration

- **Kept comment**: A soft-deleted comment keeps everything but its deletion state, and the comment list of its post
  still shows it as a deleted comment.
- **Deletion by the author**: A comment that its author deletes is also recorded as deleted by its author.
- **Comment abuse-report approval**: Approving the abuse report of a comment soft-deletes the comment and cancels its
  choice, so another comment of the post can be chosen. The auto abuse report of the comment is kept.
- **Comment abuse-report dismissal**: Dismissing the abuse report of a comment restores the comment when an approval
  soft-deleted it.
- **Precedence of the author's deletion**: A comment that its author deleted is never restored.
- **Choice after restoration**: A restored comment whose choice an approval cancelled stays unchosen.

---

## 5. Counts and Queries

- **Comment count of a post**: The comment count of a post includes its soft-deleted comments.
- **Comments written by a member**: The list and the total of the comments written by a member exclude soft-deleted
  comments.
- **Post search by comment**: A search for posts by comment content ignores soft-deleted comments.
- **Identifier and nickname of a withdrawn member**: A response field that holds the identifier or nickname of a
  withdrawn member is null, and the response marks the member as withdrawn. The list of agreements to terms for admins
  is an exception.
- **Agreements to terms of a withdrawn member**: The list of agreements to terms for admins returns the identifier of a
  withdrawn member as stored, because only the identifier tells whose agreement each one is.
- **Content of a withdrawn member**: A post or comment of a withdrawn member is returned with its content, without the
  profile image of its author.
