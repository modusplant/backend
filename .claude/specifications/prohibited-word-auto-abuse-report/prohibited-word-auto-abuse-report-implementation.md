# Prohibited Word Auto Abuse Report Implementation

---

## 1. Purpose

Automatically report prohibited words in posts and comments to admins through the existing abuse-report dashboards,
built on the existing `ProhibitedWordEngine`.

---

## 2. Scope

| Item | Decision |
|---|---|
| Inspection targets | Published post title and body (create and update); comment content (register and update) |
| Action | Flag for admin review only; nothing is blocked or given Hidden processing automatically |
| Report decision | The auto abuse report follows the latest write, so a re-edit below the threshold removes it; the texts of one write are scored together, each text's occurrences counted on their own |
| Masking | Post title and body of published posts and drafts (create and update) are masked |
| Admin surface | The existing post/comment abuse-report dashboards, with an auto-detection marker |
| Data deletion | An auto abuse report depends only on its target, never on abuse reports: every flow that hard-deletes a post or comment deletes its auto abuse reports, and a soft-deleted comment keeps them |
| Cost | No new container, no external application programming interface (API), no machine learning (ML) runtime, and no new library |

Non-goals: auto abuse reports on profile introductions, admin notifications.

---

## 3. Structure Design

### 3.1 End-to-End Flow

From a published write to an auto-detected dashboard row:

```
PostController.createPost/updatePost ┐
CommentController.register/updateContent ┴→ ProhibitedWordHolder.inspectProhibitedWord per text → ProhibitedWordInspection
 # the write saves the masked text in place of the submitted text
 ↓
PostController / CommentController after the save, by the matches of the write's texts
 ├[published post or comment, with matches or by an update]→ PostProhibitedWordMatchInspectedEvent /
 │ CommentProhibitedWordMatchInspectedEvent (matches per text, possibly empty)
 └[draft, or create or register without matches]→ stop
 ↓ @Async("memberDomainExecutor") @TransactionalEventListener(AFTER_COMMIT)
MemberEventListener.reflectAutoAbuseReport per event, inside acquireAndProcess
 ↓
ProhibitedWordHolder.detectProhibitedWord(event's matches)
 ├[kill switch off]→ ProhibitedWordDetectionResult.DISABLED → stop
 └[kill switch on]→ ProhibitedWordDetectionResult.of(matches, ProhibitedWordAutoAbuseReportProperties)
   # score summed from the matched words' severities: reportable at or above the threshold, clean below it;
   # dated by the detection time
 ↓ in one transaction, if the target still exists
AutoAbuseReportJpaStore.autoReportPostAbuse / autoReportCommentAbuse (target, detection result) # reflect rules
 ├[reportable]→ auto abuse report row written, dashboard row given auto marking
 └[clean]→ auto abuse report row deleted, dashboard row given auto unmarking or deleted if auto-only
```

- Detection runs after the write commits, so the write path gains no latency and a detection failure never rolls back a
  user's post or comment.
- The engine matches each text once: the matches that masking finds travel in the event, so detection only scores them
  and never rescans the text.
- One inspected event per target type carries the write's matches, empty or not, because detection treats a score
  below the threshold and no matches alike as clean, and a clean detection lets a re-edit remove the earlier auto
  abuse report. A create or register without matches publishes nothing, because its target holds no auto abuse report
  yet.
- The handlers are added to `MemberEventListener` and run inside its private `acquireAndProcess` bulkhead, so auto
  abuse reporting shares the `adminSemaphore` and its timeout; a separate listener class could inject the semaphore,
  but would have to duplicate that private method to share the bulkhead.
  A detection skipped by a bulkhead timeout is dropped with a warning log and not retried, the same as every other task
  behind that bulkhead.

### 3.2 Package Structure

Packages are relative to `src/main/java/kr/modusplant/`. Classes marked `existing` are changed; every other class is
new.

- `infrastructure/prohibitedword/`
  - `ProhibitedWordHolder` — existing; detects the matches of a write's texts, one list per text
  - `ProhibitedWordDetectionResult` — existing; counts each text's occurrences on their own, so the same keyword at
    the same span of two texts counts twice
- `infrastructure/prohibitedword/persistence/jpa/repository/`
  - `AutoAbuseReportJpaStore` — Applies the auto abuse report reflect rules
- `domains/post/adapter/controller/`
  - `PostController` — existing; masks the post title and body, and publishes the inspected event of a published write
- `domains/member/adapter/listener/`
  - `MemberEventListener` — existing; detects the matches of an inspected event and reflects the auto abuse report

- `infrastructure/prohibitedword/` owns auto abuse reports, because the server writes them by policy, not a member by
  an activity. The member domain owns the dashboards, which also collect the abuse reports of members. The post and
  comment domains only publish events, as they already do for `CommentRegisterEvent`.

### 3.3 Implementation-Wide Changes

#### 3.3.1 Claude Document Changes

Every step's Claude document changes follow these rules:
- Paths are relative to `.claude/`.
- Three policies hold the prohibited-word policy across domains:
  - `documents/policy/prohibited-word-matching-policy.md` holds the dictionary and the matching that every other
    prohibited-word flow acts on, and is the parent of the other two.
  - `documents/policy/prohibited-word-filtering-policy.md` holds masking and nickname rejection.
  - `documents/policy/prohibited-word-auto-abuse-report-policy.md` holds the score, the auto abuse report properties,
    the inspected event publishing, the auto abuse report reflection, and its display on the dashboards.
- `documents/policy/abuse-report-policy.md` holds the dashboard rows, the separation of auto abuse reports from abuse
  reports, and the admin decision. It applies to every flow that reports a post or comment for admin review, which
  contains every flow of the auto abuse report policy, so it is a parent of that policy.
- A fact that both the filtering policy and the auto abuse report policy need, such as a dictionary entry rule, goes
  into the matching policy, because neither of them can depend on the other.
- Each policy states every implementation fact of `infrastructure/prohibitedword/` it needs in its own sentences,
  without naming the rule that covers it, because a parent document does not depend on its children.
- A policy uses a term this implementation coins only after its own Glossary section or a parent policy defines it,
  because a reader cannot find the definition of a coined term anywhere else.

---

## 4. Implementation Steps

| Step | Document | Purpose | Depends on |
|---|---|---|---|
| 10 | `prohibited-word-auto-abuse-report-step-10-auto-abuse-report-storage.md` | Auto abuse report tables, dashboard columns, entities, and Jakarta Persistence API (JPA) store | — |
| 11 | `prohibited-word-auto-abuse-report-step-11-event-publish-sites.md` | Post masking, inspected events, their publish sites, and per-text scoring | 10 |
| 12 | `prohibited-word-auto-abuse-report-step-12-detection-listener.md` | Handlers that detect and write | 10, 11 |
| 13 | `prohibited-word-auto-abuse-report-step-13-admin-read-model.md` | Dashboard read models | 10, 12 |
| 14 | `prohibited-word-auto-abuse-report-step-14-data-deletion.md` | Auto abuse report rows in every deletion flow | 10, 12 |

---

## 5. Constraints

- Every step's result must build and pass its tests.

---

## 6. Reference Documents

| Document | Content |
|---|---|
| `prohibited-word-auto-abuse-report-reference-obfuscation-coverage.md` | Taxonomy of obfuscation (OB) techniques (OB-01–OB-44) and how the engine handles each |

---

## 7. Glossary

- **Published post, draft**: A post visible to every member, or a post visible only to its author
  (`isPublished = false`)
- **Inspected event**: `PostProhibitedWordMatchInspectedEvent` or `CommentProhibitedWordMatchInspectedEvent`, which
  hands the matches of a published write, possibly none, to detection; a write publishes it when it has matches or is
  an update
- **Abuse report**: A report that a member submits on a post or comment for admin review, as distinct from an auto
  abuse report
- **Auto abuse report**: A report that the detector writes for admin review while the latest write of its target is
  reportable, stored apart from abuse reports and never counted in them
- **Dashboard row**: One row of `comm_post_abuse_report_dashboard` or `comm_comment_abuse_report_dashboard`, which the
  admin reviews per target
- **Auto-only row**: A dashboard row without abuse reports: `report_count = 0`, null `first_reported_at` and
  `last_reported_at`
- **Detection time**: The `detectedAt` of a `ProhibitedWordDetectionResult`, the time at which `of` creates the result
  in the asynchronous handling, later than the write's save; the auto abuse report's `detected_at` and the dashboard
  row's `auto_detected_at` hold it
- **Auto marking, auto unmarking**: Setting `isAutoDetected` to true and `autoDetectedAt` to the detection time on a
  dashboard row, or `isAutoDetected` to false and `autoDetectedAt` to null
- **Bulkhead**: A semaphore that caps how many tasks of one kind run at once, so they cannot exhaust the shared
  connection pool
- **Hidden processing**: Making a whole post or comment invisible to other members, as distinct from masking, which
  covers only the matched characters
- **Withdrawal step**: One numbered step of the member withdrawal flow in the data-deletion policy
- **OB ID**: The ID of an evasion technique in `prohibited-word-auto-abuse-report-reference-obfuscation-coverage.md`
