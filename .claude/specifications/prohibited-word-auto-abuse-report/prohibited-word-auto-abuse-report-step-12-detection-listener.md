# Step 12: Detection Listener

Expands `prohibited-word-auto-abuse-report-implementation.md`.

## 1. Purpose

Connects the step 11 events to detection and storage. It is the first step that changes stored data in response to
user content, so it is kept apart from the pieces it joins.

---

## 2. Scope

- **Action**: `MemberEventListener` writes only through `AutoAbuseReportJpaStore`, so a detection changes the auto
  abuse report and the auto-detection marker of the dashboard row, and never the post, the comment, or their
  visibility.

---

## 3. Structure Design

### 3.1 Component Flow

```
Post/CommentProhibitedWordMatchInspectedEvent (matches, possibly empty)
 ↓ @Async("memberDomainExecutor") @TransactionalEventListener(AFTER_COMMIT)
MemberEventListener.reflectAutoAbuseReport(event), one overload per event, inside acquireAndProcess
 ↓
ProhibitedWordHolder.detectProhibitedWord(event.matches())
 ├[isDisabled()]→ stop
 └[reportable or clean]→ continue
 ↓ in one transaction, if the target still exists
AutoAbuseReportJpaStore.autoReportPostAbuse / autoReportCommentAbuse (target, detection result)
```

### 3.2 Package Structure

- `domains/member/adapter/listener/`
  - `MemberEventListener` — existing; `reflectAutoAbuseReport` detects the matches of each inspected event and reflects
    the detection through `AutoAbuseReportJpaStore` (§4.1)

### 3.3 Step-Specific Changes

#### 3.3.1 Claude Document Changes

| Document | Section | Change |
|---|---|---|
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | Header | The inspected event handlers of `MemberEventListener`, which call `detectProhibitedWord`, join the flows it applies to, and the statements that no flow calls `detectProhibitedWord` and that no listener handles the inspected events are removed |
| `documents/policy/abuse-report-policy.md` | Header | The statement that no flow writes an auto abuse report is removed |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | Parent Document | `.claude/documents/policy/abuse-report-policy.md` joins for the separation of auto abuse reports from abuse reports (§1), the admin decision that the reflection keeps except on an auto-only row it deletes (§2), and the dashboard and auto abuse report terms (§3) |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | New §3 Auto Abuse Report Reflection, §3.1 Targets and Decision, before Glossary, which becomes §4 | Post title and body (published create and update) and comment content (register and update) get an auto abuse report when the detection of the write is reportable; a disabled detection writes and deletes nothing; the auto abuse report reflect rules, dated by the detection time: a detection with an earlier detection time than the stored auto abuse report is dropped, a reportable one writes or overwrites the auto abuse report and gives the dashboard row auto marking, inserting an auto-only row when the target has no dashboard row, and a clean one, such as that of a clean re-edit, deletes the stored auto abuse report, if any, and with it the auto-only row, or gives a dashboard row with abuse reports auto unmarking; the two accepted gaps of these rules: an earlier reportable detection written after a clean one is reflected, because the clean one left no auto abuse report to compare with, and an older write detected after a newer one overwrites the newer one's result until the next write of the target, because the detection time follows the order of detection, not of the writes; nothing is blocked or given Hidden processing |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | New §3.2 Timing (`MemberEventListener`) | After-commit asynchronous handling in the `adminSemaphore` bulkhead, and a timed-out detection dropped without retry |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | §4 Glossary | The terms §3 uses among **Bulkhead** and **Hidden processing** |

**From step 11** (§3.3.1): The auto abuse report policy's header states that no listener handles the inspected events,
§2 holds the inspected event publishing, and §3 is its Glossary.

---

## 4. Technical Details

### 4.1 Handlers

- `MemberEventListener` declares its constructor explicitly, so the new dependencies (`ProhibitedWordHolder`,
  `AutoAbuseReportJpaStore`, the post and comment existence checks) are added to it by hand.
- The `adminSemaphore` timeout of `acquireAndProcess` is `app.semaphore.datasource.bulkhead.admin.timeout-ms`, and
  `acquireAndProcess` logs a task failure.
- The overloads follow the existing `reflectReportDashboard(PostAbuseReportEvent)` and
  `reflectReportDashboard(CommentAbuseReportEvent)`, which share one name across event types.
- An event with empty matches is detected like any other rather than reflected as clean directly, so the kill switch
  stops it too.
- Detection runs before any transaction, so a disabled detection stops without opening one.
- A clean detection is reflected too, so that a re-edit below the threshold or without matches removes the earlier auto
  abuse report. A missing target writes nothing and is logged.

**From step 11** (§4.1, §4.4): Each event carries `matches`, one list per text (a post's title and body, or a comment's
content), which are all empty only for an update without matches; `detectProhibitedWord` takes `matches` as it is.

---

## 5. Other Implementation Requirements

- When the step is done, a published post with a severe prohibited word creates an auto-detected dashboard row, and a
  post with a single severity-2 prohibited word creates none; re-editing the first post without prohibited words
  deletes its auto-only row.
