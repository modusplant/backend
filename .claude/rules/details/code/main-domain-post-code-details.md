---
paths:
  - "src/main/java/kr/modusplant/domains/post/**"
---

# Main Domain Post Details

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Post Deletion

- A deletion by the author saves the view count in Redis to the DB first, because its key is removed after the commit.
- An approval publishes no `PostDeleteEvent`, so the comments of the post stay as they are, and the Redis key that
  caches the path of its chosen comment expires by its TTL.
