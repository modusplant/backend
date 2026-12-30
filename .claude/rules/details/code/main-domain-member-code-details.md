---
paths:
  - "src/main/java/kr/modusplant/domains/member/**"
---

# Main Domain Member Details

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Decisions

The events of an approval and a dismissal are consumed synchronously within the transaction of the decision, so that
the decision and the state of the post or comment commit together.

---

## 2. Comment-Choice Cache

The Redis key that caches the path of the chosen comment of a post is deleted in three cases:
- A choice is rolled back, or an approval of a comment commits: only when the key holds the path of the comment
  concerned.
- The deletion of the post by its author commits: whichever path the key holds.

---

## 3. Withdrawal

- The effects outside the DB take effect asynchronously only after the commit, although their events and tasks are
  published within the transaction: the removal of the profile image from S3 and of the search history and
  recently-viewed list from Redis, the revocation of the provider access token, and the blacklisting of the access
  token.
- No `PostDeleteEvent` is published for the drafts that a withdrawal deletes, because a draft has no comments.
- A check constraint allows a null `nickname` in `site_member` only when `is_withdrawn` is `true`.

---

## 4. Auto Marking

The `*AutoAbuseReportEvent` and `*AutoAbuseReportDeleteEvent` of one post or comment are consumed asynchronously after
the commit, so they may be consumed in the reverse order of their publication. The consumer therefore looks up the auto
abuse report stored at the time of consumption, and does not rely on the kind of the event alone:
- `*AutoAbuseReportEvent`: auto marking is skipped when no auto abuse report is stored. Otherwise, auto marking records
  the analysis time of the stored auto abuse report.
- `*AutoAbuseReportDeleteEvent`: auto unmarking is skipped when an auto abuse report is stored.

The consumer does not validate that the post or comment of either event exists:
- Post: an approval deletes the auto abuse report and the dashboard row together with the post, so an event consumed
  after it has nothing to change. A validation would log this normal case as an error.
- Comment: an auto abuse report is written only for a stored comment, and a deleted comment stays stored.
