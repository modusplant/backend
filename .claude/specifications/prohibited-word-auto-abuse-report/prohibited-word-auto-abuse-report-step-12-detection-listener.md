# Step 12: Detection Listener

Expands `prohibited-word-auto-abuse-report-implementation.md`.

## 1. Purpose

Connects the inspected events to detection and storage. It is the first step that changes stored data in response to
user content, so it is kept apart from the pieces it joins.

---

## 2. Scope

- **Action**: `ProhibitedWordEventListener` writes only through `AutoAbuseReportJpaStore`, so a detection changes the
  auto abuse report and the auto-detection marker of the dashboard row, and never the post, the comment, or their
  visibility.

---

## 3. Structure Design

### 3.1 Component Flow

```
Post/CommentProhibitedWordMatchInspectedEvent (matches, possibly empty)
 ↓ @Async("prohibitedWordExecutor") @TransactionalEventListener(AFTER_COMMIT)
ProhibitedWordEventListener.reflectAutoAbuseReport(event), one overload per event, inside acquireAndProcess
 ↓
ProhibitedWordHolder.detectProhibitedWord(event.matches())
 ├[isDisabled()]→ stop
 └[reportable or clean]→ continue
 ↓ in one transaction, if the target still exists
AutoAbuseReportJpaStore.autoReportPostAbuse / autoReportCommentAbuse (target, detection result)
```

### 3.2 Package Structure

- `infrastructure/prohibitedword/`
  - `ProhibitedWordEventListener` — `reflectAutoAbuseReport` detects the matches of each inspected event and reflects
    the detection through `AutoAbuseReportJpaStore` (§4.1)

### 3.3 Step-Specific Changes

#### 3.3.1 Claude Document Changes

| Document | Section | Change |
|---|---|---|
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | Header | The inspected event handlers of `ProhibitedWordEventListener`, which call `detectProhibitedWord`, join the flows it applies to, and the statements that no flow calls `detectProhibitedWord` and that no listener handles the inspected events are removed |
| `documents/policy/abuse-report-policy.md` | Header | The statement that no flow writes an auto abuse report is removed |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | Parent Document | `.claude/documents/policy/abuse-report-policy.md` joins for the separation of auto abuse reports from abuse reports (§1), the admin decision that the reflection keeps except on an auto-only row it deletes (§2), and the dashboard and auto abuse report terms (§3) |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | New §3 Auto Abuse Report Reflection, §3.1 Targets and Decision, before Glossary, which becomes §4 | Post title and body (published create and update) and comment content (register and update) get an auto abuse report when the detection of the write is reportable; a disabled detection writes and deletes nothing; the auto abuse report reflect rules, dated by the detection time: a detection with an earlier detection time than the stored auto abuse report is dropped, a reportable one writes or overwrites the auto abuse report and gives the dashboard row auto marking, inserting an auto-only row when the target has no dashboard row, and a clean one, such as that of a clean re-edit, deletes the stored auto abuse report, if any, and with it the auto-only row, or gives a dashboard row with abuse reports auto unmarking; the two accepted gaps of these rules: an earlier reportable detection written after a clean one is reflected, because the clean one left no auto abuse report to compare with, and an older write detected after a newer one overwrites the newer one's result until the next write of the target, because the detection time follows the order of detection, not of the writes; nothing is blocked or given Hidden processing |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | New §3.2 Timing (`ProhibitedWordEventListener`) | After-commit asynchronous handling in the `adminSemaphore` bulkhead, and a timed-out detection dropped without retry |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | §4 Glossary | The terms §3 uses among **Bulkhead** and **Hidden processing** |

---

## 4. Technical Details

### 4.1 Handlers

- `ProhibitedWordEventListener` depends on the `adminSemaphore` bean, `ProhibitedWordHolder`,
  `AutoAbuseReportJpaStore`, `PostJpaRepository`, `CommentJpaRepository`, and `TransactionTemplate`.
- `prohibitedWordExecutor` is a new virtual thread executor, because each infra with an asynchronous listener has its
  own: `AsyncExecutorName` gains its name, and `AsyncConfig` gains its bean and its entry in
  `asyncExecutorShutdownLifecycle`, without which shutdown does not wait for running detections.
- `acquireAndProcess` is a private method of the listener, as in `NotificationEventListener`: it waits for the semaphore
  up to `app.semaphore.datasource.bulkhead.admin.timeout-ms`, logs a timeout as a warning and a task failure as an
  error, and releases the semaphore only when it was acquired.
- `PostJpaRepository.existsByUlid` and `CommentJpaRepository.existsByPostUlidAndPath` check that the target still
  exists, in the transaction of the reflection.
- The listener converts the target of an event to the `ActivitySubjectPostId` or `ActivitySubjectCommentId` that
  `AutoAbuseReportJpaStore` takes.
- An event with empty matches is detected like any other rather than reflected as clean directly, so the kill switch
  stops it too.
- Detection runs before any transaction, so a disabled detection stops without opening one.
- A clean detection is reflected too, so that a re-edit below the threshold or without matches removes the earlier auto
  abuse report. A missing target writes nothing and is logged.

---

## 5. Other Implementation Requirements

- When the step is done, a published post with a severe prohibited word creates an auto-detected dashboard row, and a
  post with a single severity-2 prohibited word creates none; re-editing the first post without prohibited words
  deletes its auto-only row.
