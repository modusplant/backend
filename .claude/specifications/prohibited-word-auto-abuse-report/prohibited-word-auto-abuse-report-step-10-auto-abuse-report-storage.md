# Step 10: Auto Abuse Report Storage

Expands `prohibited-word-auto-abuse-report-implementation.md`.

## 1. Purpose

Creates the persistence for auto abuse reports, the auto-detection marker and the status change time on the dashboards,
and the Jakarta Persistence API (JPA) store that step 12 writes through. It is separate from detection so that the
schema, entities, and reflect rules can be tested without the inspected events that start a detection (implementation
document §3.1), which steps 11 and 12 publish and handle.

---

## 2. Scope

- **Report decision**, the auto abuse report following the latest write: a reportable detection writes the auto abuse
  report, overwriting the stored one if there is one, and a clean detection deletes the stored one if there is one;
  when the stored auto abuse report has a later detection time than the incoming detection, reportable or clean, the
  incoming detection is dropped and changes nothing (§3.3.1).

---

## 3. Structure Design

### 3.1 Component Flow

```
AutoAbuseReportJpaStore.autoReportPostAbuse / autoReportCommentAbuse (target, detection result)
 # reflect rules, caller's transaction
 ├→ Post/CommentAutoAbuseReportJpaRepository → Post/CommentAutoAbuseReportEntity
 │ (score, MatchedWordEntityRecord list, detectedAt); deleted on a clean detection
 └→ Post/CommentAbuseReportDashboardEntity → auto marking or unmarking (isAutoDetected, autoDetectedAt);
   an auto-only row deleted on a clean detection
ReportDashboardRepositoryAdapter.reflectPostAbuseReport / reflectCommentAbuseReport (abuse report)
 └→ Post/CommentAbuseReportDashboardEntity → reportCount, firstReportedAt when null, lastReportedAt
ReportDashboardRepositoryAdapter.dismiss/approve PostAbuseReport / CommentAbuseReport (admin decision)
 └→ Post/CommentAbuseReportDashboardEntity → status, statusChangedAt
```

### 3.2 Package Structure

- `infrastructure/prohibitedword/`
  - `ProhibitedWordDetectionResult` — existing; carries the detection time, which `of` sets (§4.2)
- `infrastructure/prohibitedword/exception/`
  - `NotAllowedAutoAbuseReportException` — rejects the reflection of a disabled detection (§4.2)
- `infrastructure/prohibitedword/persistence/jpa/repository/`
  - `AutoAbuseReportJpaStore` — applies the reflect rules with the auto abuse report JPA repositories, the member
    domain's dashboard JPA repositories, and the post domain's `PostJpaRepository`, in the caller's transaction (§4.2)
- `domains/member/framework/outbound/`
  - `ReportDashboardRepositoryAdapter` — existing; an abuse report also sets `firstReportedAt` on a row without one
    (§4.1)

### 3.3 Step-Specific Changes

#### 3.3.1 Storage

The migrations take the next free versions after `V7.5.8`:
- `schema/V7.5.9__Create_auto_abuse_report_tables.sql` creates the new tables and their indexes.
- `schema/V7.5.10__Add_auto_detection_columns_to_abuse_report_dashboard.sql` makes the dashboard changes other than
  `status_changed_at`.
- `schema/V7.5.11__Add_status_changed_at_to_abuse_report_dashboard.sql` adds `status_changed_at` to both dashboard
  tables.

New tables (one row per target while its latest write is reportable, overwritten by each reportable detection and
deleted by a clean one, dated by the detection time):

| Table | Key | Columns |
|---|---|---|
| `comm_post_auto_abu_rep` | `post_ulid` | `score integer`, `matched_words jsonb`, `detected_at timestamp` |
| `comm_comment_auto_abu_rep` | `post_ulid`, `path` | same as above |

- `matched_words` stores one `MatchedWordEntityRecord` (keyword, count) per distinct `keyword` among the matches, never
  the user's raw text; the count is the number of the keyword's distinct original spans, so it counts an occurrence
  once, as the score does.

Dashboard changes (`comm_post_abuse_report_dashboard`, `comm_comment_abuse_report_dashboard`):

| Column | Purpose |
|---|---|
| `is_auto_detected boolean` | Whether the latest detection of the target is reportable |
| `auto_detected_at timestamp` (nullable) | Detection time of the latest reportable detection, null exactly when `is_auto_detected` is false |
| `status_changed_at timestamp` (nullable) | Time of the latest dismiss or approve, null on a row with no recorded status change, so that an SQL query can find the targets edited after the admin's decision |
| `first_reported_at`, `last_reported_at` (existing) | Become nullable; abuse report times only, null on an auto-only row |

`is_auto_detected` is added as nullable, backfilled with `UPDATE ... SET is_auto_detected = false`, then set to
`NOT NULL`, with no `DEFAULT`. `first_reported_at` and `last_reported_at` drop `NOT NULL`, so that an auto-only row
can leave both null. `status_changed_at` is not backfilled, because no stored data tells when the status of an existing
row changed.

Reflect rules of one detection that is not disabled, run in the caller's transaction:

| Detection | Stored state | Auto abuse report row | Dashboard row |
|---|---|---|---|
| Any | Auto abuse report row with a later detection time than the incoming detection | Unchanged, because the asynchronous detection handlers of step 12 can write in a different order than they detect, and an earlier detection must not overwrite a later one | Unchanged |
| Reportable | No dashboard row | Inserted | Inserted with `report_count = 0`, `UNCHECKED`, null `first_reported_at` / `last_reported_at`, and auto marking |
| Reportable | Dashboard row in `UNCHECKED` | Inserted or overwritten | Auto marking; the status and the abuse report fields unchanged |
| Reportable | Dashboard row in `DISMISSED` or `BLINDED` | Inserted or overwritten | Auto marking; the abuse report fields unchanged, and the status too, because only an admin's dismiss or approve changes it (§3.3.2) |
| Clean | No auto abuse report row | None to delete | Unchanged |
| Clean | Auto abuse report row, and dashboard row with `report_count = 0` | Deleted | Deleted, in any status, because nothing is left to review |
| Clean | Auto abuse report row, and dashboard row with `report_count > 0` | Deleted | Auto unmarking; the status and the abuse report fields unchanged |

- The first row of the table takes precedence over the others, and the others exclude each other.
- A clean detection deletes the auto abuse report row, so an earlier reportable detection that is written after it finds
  no row to compare with and is reflected; this gap is accepted.
- The detection time follows the order of detection, not of the writes, so when the handler of an older write detects
  after the handler of a newer write, the older write's detection overwrites the newer one's until the next write of
  the target; this gap is accepted.
- Every auto-only row has an auto abuse report row, because a reportable detection writes both and a clean one deletes
  both.

#### 3.3.2 Claude Document Changes

| Document | Section | Change |
|---|---|---|
| `documents/policy/abuse-report-policy.md` | New document, header | Defines how reported posts and comments are collected on the abuse-report dashboards and how an admin's decision on them holds; applies to every flow that reports a post or comment for admin review, by an abuse report or an auto abuse report, from the write or report that starts it to the admin's review, and states that no flow writes an auto abuse report |
| `documents/policy/abuse-report-policy.md` | New §1 Dashboard Rows | One dashboard row per target collects its abuse reports and its auto abuse report, so an admin reviews one row per target; a dashboard row is based on abuse reports, so by default a new row stands for its first abuse report: it is inserted in `UNCHECKED` with `report_count = 1`, both report times, and no auto marking, and each later abuse report increments `report_count` and sets `last_reported_at`; an auto abuse report is stored apart from abuse reports and never changes `report_count`, `first_reported_at`, or `last_reported_at` of an existing row; an auto-only row is the exception to the default, inserted in `UNCHECKED` with an explicit `report_count = 0`, null report times, and auto marking, and its first abuse report also sets `first_reported_at` |
| `documents/policy/abuse-report-policy.md` | New §2 Admin Decision | Only an admin's dismiss (`DISMISSED`) or approve (`BLINDED`) changes the status of a dashboard row; a later abuse report, edit of the target, auto marking, or auto unmarking never changes it; an auto-only row is the exception to keeping the decision, deleted with its auto abuse report whatever its status, because nothing is left to review; each dismiss or approve also sets `status_changed_at`, null on a row with no recorded status change |
| `documents/policy/abuse-report-policy.md` | New §3 Glossary | **Abuse report**, **Dashboard row**, **Auto abuse report**, **Auto-only row**, **Detection time**, **Auto marking, auto unmarking** |
| `documents/policy/soft-and-hard-data-deletion-policy.md` | New §5 Known Issues, before Glossary, which becomes §6 | No deletion flow deletes the auto abuse report rows of the posts and comments it hard-deletes, so such a row outlives its target; to be resolved later |

---

## 4. Technical Details

### 4.1 Dashboard Entities

- `PostAbuseReportDashboardEntity` and `CommentAbuseReportDashboardEntity` default `reportCount` to 1 and `status` to
  `UNCHECKED` in `prePersist`, so the store sets `reportCount = 0` explicitly on an auto-only row.
- `prePersist` defaults `isAutoDetected` to `false`, so the abuse-report path of
  `ReportDashboardRepository.reflectPostAbuseReport` and `reflectCommentAbuseReport` inserts a row without setting it.
- Only the abuse-report path writes `firstReportedAt` and `lastReportedAt`; `AutoAbuseReportJpaStore` leaves both
  null on an auto-only row and unchanged on an existing row.
- The auto marking and the auto unmarking each set `isAutoDetected` and `autoDetectedAt` together, so `autoDetectedAt`
  is null exactly when `isAutoDetected` is false.
- `ReportDashboardRepositoryAdapter.reflectPostAbuseReport` and `reflectCommentAbuseReport` set `firstReportedAt` on an
  existing row whose `firstReportedAt` is null, next to the existing `report_count` increment and `lastReportedAt`
  update, so the first abuse report of an auto-only row is dated like that of a new row.
- `dismiss` and `approve` each set `status` and `statusChangedAt` together.
- A dismiss or approve of a deleted auto-only row fails as not found, as for any missing row.

### 4.2 Auto Abuse Report Entities and JPA Store

- Each auto abuse report entity overwrites its score, matched words, and detection time in place, so one row per target
  holds the result of the latest reportable detection.
- `CommentAutoAbuseReportEntity` is keyed by `CommentAutoAbuseReportCompositeKey` (`post_ulid`, `path`).
- `AutoAbuseReportJpaStore` has one operation per target, `autoReportPostAbuse` and `autoReportCommentAbuse`,
  taking the target identifiers and a reportable or clean `ProhibitedWordDetectionResult`. It compares the result's
  detection time with the stored `detected_at` to apply the first reflect rule, and throws
  `NotAllowedAutoAbuseReportException` on a disabled result before reading or writing anything, so a caller that does
  not stop at a disabled detection fails in either stored state.
- `ProhibitedWordDetectionResult.of` sets the detection time to the current time when it creates the result, and
  `DISABLED` has none, because a disabled detection is never reflected.

---

## 5. Other Implementation Requirements

- When the step is done, `V7.5.9`, `V7.5.10`, and `V7.5.11` apply locally, no `is_auto_detected` is null,
  `first_reported_at` and `last_reported_at` are nullable, and a dismiss or approve sets `status_changed_at`.

---

## 6. Glossary

- **Abuse report fields**: The `report_count`, `first_reported_at`, and `last_reported_at` of a dashboard row, which
  only an abuse report changes on an existing row
