---
paths:
  - "src/main/java/kr/modusplant/domains/post/**"
---

# Main Domain Post Details

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`
- `.claude/documents/term/communication-content-comment-term.md`
- `.claude/documents/term/data-deletion-term.md`
- `.claude/documents/policy/prohibited-word-policy.md`
- `.claude/documents/policy/soft-and-hard-data-deletion-policy.md`

---

## 1. Package Structure

- `PostAdminEventListener` — deletes a post on an approval
- `PostEventListener` — removes the recently-viewed list of a member after the member's withdrawal, and the Redis keys
  of a post after its author deletes it

---

## 2. Write Workflow

- On create and update, the title and the body are masked before the post is built. An update verifies the caller as
  the author of the post before masking.
- After the save, a create whose title or body has a match, and every update, publishes
  `PostProhibitedWordMatchInspectedEvent` with one list of matches for the title and one for the body.

---

## 3. Deletion Workflow

**Deletion by the author**:
1. The caller is verified as the author of the post.
2. The view count in Redis, when present, is saved to the DB, because its key is removed after the commit.
3. The post is soft-deleted by setting `is_deleted_softly` to `true`.
4. `PostDeleteEvent` is published. The other domains react to it on their own data.
5. After the commit, `PostEventListener` removes the recently-viewed entries, the view count, and the view locks of the
   post from Redis. A failed removal is only logged.

**Post abuse-report deletion**: `PostAdminEventListener` runs these steps synchronously within the transaction of the
approval, for a soft-deleted post as well:
1. Published post only: its likes, bookmarks, abuse reports, and recently-viewed entries in Redis are deleted.
2. The dashboard row and the auto abuse report are deleted.
3. The S3 files that the content of the post refers to are deleted synchronously.
4. The post is deleted.

- An approval publishes no `PostDeleteEvent`, so the comments of the post stay as they are, and the Redis key that
  caches the path of its chosen comment expires by its TTL.

---

## 4. Post Lists

Among the queries of a cursor-based list, only the lookup of the post that the cursor points to includes soft-deleted
posts.
