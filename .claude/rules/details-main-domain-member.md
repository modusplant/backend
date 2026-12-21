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
- `.claude/documents/policy/abuse-report-policy.md`
- `.claude/documents/policy/prohibited-word-policy.md`
- `.claude/documents/policy/soft-and-hard-data-deletion-policy.md`
- `.claude/documents/tech-stack/bulkhead-pattern-implementation.md`
- `.claude/documents/tech-stack/open-authentication-implementation.md`

---

## 1. Package Structure

- `Member`, `MemberProfile`, `ProposalOrBugReport` — aggregate roots
- `MemberEventListener` — reflects abuse reports on the dashboards and removes comment-choice cache keys in the cases
  of §4
- `MemberSocialTranslator` — verifies a social account through the `social-identity` domain and obtains the provider
  access token to revoke on a withdrawal; when the `local` profile is active, it treats the authorization code of a
  withdrawal request as one issued to a frontend that runs locally

---

## 2. Profile Workflow

**Profile override**:
1. The nickname is checked for prohibited words.
2. The member must exist, no other member may hold the nickname, and the new image must exist in storage.
3. The stored profile is loaded and its current image is deleted.
4. The introduction is masked, and the profile is rebuilt with it and saved.

**Nickname in-use check**: the requested nickname is checked for prohibited words before the lookup of whether it is
in use.

---

## 3. Abuse-Report Dashboards

| Term | Columns of a dashboard row |
|---|---|
| Report count | `report_count`, 1 on insert unless given |
| First and last report time | `first_reported_at`, `last_reported_at`; a dashboard response displays the last report time as the time of the row |
| Status | `status` |
| Decision time | `status_changed_at` |
| Auto marking | `is_auto_detected` set to `true`, and `auto_detected_at` set to the analysis time |
| Auto unmarking | `is_auto_detected` set to `false`, and `auto_detected_at` set to null |

- An abuse report is reflected on its dashboard row asynchronously after the report commits, inside the admin
  bulkhead.
- An approval or dismissal verifies in the DB that the deciding member has the `ADMIN` role before it changes the row,
  because the role in the access token stays as issued until the token expires.
- An approval captures the read model of the row for the response before it publishes the approval event, because
  handling the event for a post deletes the row.

---

## 4. Comment-Choice Cache

The Redis key `choose:post:{ulid}:comment-path` holds the path of the chosen comment of a post for one hour. It is
deleted only when it holds the path of the comment concerned, in three cases: a choice is rolled back, the approval of
an abuse report on the comment commits, or the withdrawal of the comment's author commits.

---

## 5. Withdrawal Workflow

1. For a social account, `MemberSocialTranslator` verifies that the account is registered through the requested provider
   and not merely linked to it, then obtains the provider access token. A request without an authorization code or a
   provider passes only for an account that is neither registered through nor linked to a provider.
2. Events and tasks are published that take effect only after the commit:
   - Asynchronously: the S3 files of the member, and the Redis entries of the member and of the published posts (e.g.
     the search history, the view counts) are removed.
   - Synchronously: the comment-choice cache keys of the member's chosen comments are removed.
3. The notifications are deleted before posts and comments, because the query finds them through the comments.
4. The related data of every post is deleted, then the published posts are archived.
5. The related data of the comments is deleted, then the comments are archived and deleted.
6. The posts are deleted.
7. The like counts of the posts and comments that the member liked are decreased, before the likes are deleted in
   step 10.
8. The withdrawal reason and opinion are saved to `site_member_withdraw`.
9. The member identifiers are set to null in the archived posts, the archived comments, and the proposal or bug reports,
   archived or not.
10. The remaining rows of the member are deleted.
11. Tasks are published that take effect only after the commit, asynchronously: the provider access token is revoked,
    and the access token is blacklisted. A failed revocation is only logged.

---

## 6. Proposal or Bug Report Removal

The report is archived and deleted in one transaction, and its images are removed from S3 asynchronously after the
commit.
