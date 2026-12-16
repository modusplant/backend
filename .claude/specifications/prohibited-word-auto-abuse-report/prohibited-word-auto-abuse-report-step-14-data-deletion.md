# Step 14: Data Deletion

Expands `prohibited-word-auto-abuse-report-implementation.md`.

## 1. Purpose

Removes auto abuse report rows in every flow that hard-deletes their post or comment, so no auto abuse report outlives
its target. It is separate from storage because it touches the post and member deletion flows and the data-deletion
policy document.

---

## 2. Scope

- **Data deletion**: the auto abuse report tables join the deletes of post deletion, post abuse-report approval, and
  withdrawal steps 3 and 4, and comment abuse-report approval keeps them, because it only soft-deletes the comment
  (§4.1).

---

## 3. Structure Design

### 3.1 Component Flow

```
PostController.deletePost / PostAdminEventListener.deletePost
 ├[published post]→ PostRepository.deletePostAbuseReportByPostId and the other published-only deletions
 └[draft]→ continue
 ↓
PostRepository.deletePostAbuseReportDashboardByPostId, then the auto abuse report deletion
 └→ PostRepositoryJpaAdapter → member domain's repositories, and PostAutoAbuseReportJpaRepository of
   infrastructure/prohibitedword
Member withdrawal
 ├→ step 3: ActivitySubjectPostJooqRepository.deleteRelatedRecordsByPostUlids
 │ └→ one dsl.batch: post abuse reports, dashboards, and comm_post_auto_abu_rep
 └→ step 4: ActivitySubjectCommentJooqRepository.deleteRelatedRecordsByMemberIdAndPostUlids
   └→ one dsl.batch: comment abuse reports, dashboards, and comm_comment_auto_abu_rep
```

### 3.3 Step-Specific Changes

#### 3.3.1 Claude Document Changes

| Document | Section | Change |
|---|---|---|
| `documents/policy/soft-and-hard-data-deletion-policy.md` | §2.2 | The auto abuse reports are listed with the abuse reports |
| `documents/policy/soft-and-hard-data-deletion-policy.md` | §2.3 | The auto abuse reports are named in post deletion and withdrawal steps 3 and 4; comment abuse-report approval keeps them |
| `documents/policy/soft-and-hard-data-deletion-policy.md` | §5 Known Issues | The auto abuse report entry is removed, with the section when no entry is left, after which Glossary becomes §5 |
| `documents/policy/soft-and-hard-data-deletion-policy.md` | Glossary | The auto abuse report term is defined |

---

## 4. Technical Details

### 4.1 Deletion Flows

| Flow | Change |
|---|---|
| Post deletion (published post and draft) | Delete `comm_post_auto_abu_rep` with the post's dashboard, because a draft can have both |
| Post abuse-report approval | Same steps as post deletion |
| Comment abuse-report approval | None: `comm_comment_auto_abu_rep` is kept, because the comment is only soft-deleted |
| Member withdrawal step 3 | Add the auto abuse reports of the published and draft posts, and delete the drafts' dashboards too |
| Member withdrawal step 4 | Add the in-scope comments' auto abuse reports |

- The new `PostRepository` operation sits next to `deletePostAbuseReportByPostId` and is called at the same sites;
  `PostRepositoryJpaAdapter` implements it with `PostAutoAbuseReportJpaRepository`, a Jakarta Persistence API (JPA)
  repository of `infrastructure/prohibitedword/`.
- In withdrawal, the auto abuse report tables join the existing `dsl.batch` deletes of
  `ActivitySubjectPostJooqRepository.deleteRelatedRecordsByPostUlids` and
  `ActivitySubjectCommentJooqRepository.deleteRelatedRecordsByMemberIdAndPostUlids`, with the same conditions as the
  abuse-report tables, so the rows of other members' targets are kept.
- Draft deletion archives nothing, but deletes the dashboard and the auto abuse report, because drafts are inspected.
- Withdrawal step 9 (rows keyed by the member) is unaffected, because the auto abuse report tables have no member
  column.

---

## 5. Other Implementation Requirements

- When the step is done, deleting a post that has an auto abuse report and withdrawing a member whose comments have auto
  abuse reports leave no auto abuse report row for those targets locally.
