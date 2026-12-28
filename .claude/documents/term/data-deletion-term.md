# Data Deletion Terms

Terms of the ways in which stored data is deleted.

---

## 1. Glossary

- **Comment abuse-report deletion** (신고에 의한 댓글 삭제): a deletion that an admin makes by accepting a report on a
  comment, that keeps the comment stored and records it as deleted separately from a soft deletion, and that can be
  undone.
- **Deleted comment** (삭제된 댓글): a comment that is still stored and is recorded as deleted by a soft deletion, a
  comment abuse-report deletion, or both.
- **Deletion type** (삭제 유형): the kind of deletion by which stored data is recorded as deleted: a soft deletion or,
  for a comment only, a comment abuse-report deletion. Data that is no longer stored has no deletion type.
- **Hard deletion** (하드 삭제): a deletion that leaves nothing of the data in its place.
- **Post abuse-report deletion** (신고에 의한 게시글 삭제): a hard deletion of a post that an admin makes by accepting a
  report on it.
- **Soft deletion** (소프트 삭제): a deletion that keeps the data stored and records it as deleted, and that is not undone.
