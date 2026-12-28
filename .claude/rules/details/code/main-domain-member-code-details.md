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
- `.claude/documents/policy/account-access-control-policy.md`
- `.claude/documents/policy/account-information-uniqueness-policy.md`
- `.claude/documents/policy/member-information-lookup-policy.md`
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
2. The existence of the member, the nickname for duplicates, and the existence of the new image in storage are checked.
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
- An approval or dismissal verifies in the DB that the deciding member has the `ADMIN` role before it changes the row.
- When the reported post or comment is no longer stored, the dashboard response shows its deletion as unknown with a
  null delete type. It also has a null nickname and shows whether the member has withdrawn as unknown, because the
  member cannot be found. A null delete type alone therefore does not mean that the post or comment is not deleted, and
  a null nickname alone does not mean that the member has withdrawn.

---

## 4. Comment-Choice Cache

The Redis key `choose:post:{ulid}:comment-path` holds the path of the chosen comment of a post for one hour. It is
deleted in three cases:
- A choice is rolled back, or the approval of an abuse report on a comment commits: only when the key holds the path of
  the comment concerned.
- The deletion of the post by its author commits: whichever path the key holds.

---

## 5. Withdrawal Workflow

1. For a social account, `MemberSocialTranslator` verifies that the account is registered through the requested provider
   and not merely linked to it, then obtains the provider access token. A request without an authorization code or a
   provider passes only for an account that is neither registered through nor linked to a provider.
2. An event and a task are published that take effect only after the commit, asynchronously: the profile image is
   removed from S3, and the search history and recently-viewed list of the member from Redis.
3. The drafts that are not soft-deleted yet are soft-deleted by setting `is_deleted_softly` to `true`. No
   `PostDeleteEvent` is published for them, because a draft has no comments.
4. The rows holding the personal data of the member are deleted, and `actor_nickname` is set to null in the
   `comm_notification` rows whose actor is the member.
5. The withdrawal reason and opinion are saved to `site_member_withdraw`.
6. In the `site_member` row, `is_active` is set to `false`, `is_withdrawn` to `true`, `nickname` to null, and
   `withdrawn_at` to the same time as the `withdrawn_at` saved in step 5. A check constraint allows a null `nickname`
   only when `is_withdrawn` is `true`.
7. Tasks are published that take effect only after the commit, asynchronously: the provider access token is revoked,
   and the access token is blacklisted. A failed revocation is only logged.

---

## 6. Proposal or Bug Report Removal

The report is archived and deleted in one transaction, and its images are removed from S3 asynchronously after the
commit.
