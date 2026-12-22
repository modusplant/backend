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
- **Other data**: Data other than a comment or a plant record is hard-deleted: nothing of it stays in its place.
- **Member withdrawal**: A member withdrawal hard-deletes the comments and plant records of the member, soft-deleted or
  not.

---

## 2. Archiving

- **Archived post**: A published post is copied to an archive, with the time of archiving, before it is hard-deleted by
  its author, by the approval of an abuse report, or by the withdrawal of its author.
- **Archived comment**: A comment that a member withdrawal hard-deletes is copied to an archive first, keeping whether
  it was soft-deleted and whether it was chosen.
- **Archived proposal or bug report**: A proposal or bug report is copied to an archive before it is hard-deleted.
- **Data without an archive**: Hard-deleted data other than a published post, a comment, or a proposal or bug report
  is removed without a copy, a draft included.
- **Anonymized records**: A member withdrawal removes the identifier of the member from archived posts, archived
  comments, and proposal or bug reports, archived or not, and keeps the rest of them.

---

## 3. Hard Deletion

- **Post deletion**: Deleting a post also deletes its likes, bookmarks, abuse reports, dashboard row, auto abuse report,
  recently-viewed entries, and files.
- **Post abuse-report approval**: Approving the abuse report of a post deletes the post with all the related data that
  its author's deletion removes.
- **Content deleted by a member withdrawal**: A member withdrawal deletes every post of the member, every comment of the
  member, and every comment in the published posts of the member.
- **Related data deleted by a member withdrawal**: A member withdrawal deletes the likes, bookmarks, abuse reports,
  dashboard rows, and auto abuse reports of the posts and comments it deletes, and the notifications that concern the
  member or that content.
- **Personal data deleted by a member withdrawal**: A member withdrawal deletes all data that belongs to the member or
  that the member submitted (e.g. the account, plant records, files, likes), except the reason and opinion of the
  withdrawal and the records it keeps without the identifier of the member.
- **Withdrawal reason**: A member withdrawal keeps the reason and opinion that the member submitted.
- **Proposal or bug report removal**: Only a proposal or bug report that an admin has marked as checked can be removed,
  and its images are deleted with it.
- **Like count**: Cancelling a like, or withdrawing the member who gave it, decreases the like count of the post or
  comment by one, never below zero.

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
