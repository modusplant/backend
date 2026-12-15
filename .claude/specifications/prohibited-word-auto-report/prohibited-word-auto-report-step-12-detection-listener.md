# Step 12: Detection Listener

Expands `prohibited-word-auto-report-implementation.md`.

## 1. Purpose

Connects the step 11 events to detection and storage (step 10). It is the first step that changes stored data
in response to user content, so it is kept apart from the pieces it joins.

---

## 2. Scope

- **Action**: `MemberEventListener` writes only through `AutoReportRepository`, so a detection changes the
  auto-report and the auto-detection marker of the dashboard row, and never the post, the comment, or their visibility.

---

## 3. Structure Design

### 3.1 Component Flow

```
Post/CommentProhibitedWordMatchInspectedEvent (matches, possibly empty; createdAt)
 ↓ @Async("memberDomainExecutor") @TransactionalEventListener(AFTER_COMMIT)
MemberEventListener.reflectAutoAbuseReport(event), one overload per event, inside acquireAndProcess
 ↓
ProhibitedWordHolder.detectProhibitedWord(event.matches())
 ├[isDisabled()]→ stop
 └[reportable or clean]→ continue
 ↓ in one transaction, if the target still exists
AutoReportRepository.autoReportPostAbuse / autoReportCommentAbuse (target, detection result, detection time)
```

### 3.2 Package Structure

- `domains/member/adapter/listener/`
  - `MemberEventListener` — existing; `reflectAutoAbuseReport` detects the matches of each inspected event and reflects
    the detection through `AutoReportRepository` (§4.1)

### 3.3 Step-Specific Changes

#### 3.3.1 Claude Document Changes

| Document | Section | Change |
|---|---|---|
| `documents/policy/prohibited-word-auto-report-policy.md` | Header | The inspected event handlers of `MemberEventListener`, which call `detectProhibitedWord`, join the flows it applies to, and the statements that no flow calls `detectProhibitedWord` and that no listener handles the inspected events are removed |
| `documents/policy/abuse-report-policy.md` | Header | The statement that no flow writes an auto-report is removed |
| `documents/policy/prohibited-word-auto-report-policy.md` | Parent Document | `.claude/documents/policy/abuse-report-policy.md` joins for the separation of auto-reports from abuse reports (§1), the admin decision that the reflection keeps (§2), and the dashboard and auto-report terms (§3) |
| `documents/policy/prohibited-word-auto-report-policy.md` | New §3 Auto-Report Reflection, §3.1 Targets and Decision, before Glossary, which becomes §4 | Post title and body (published create and update) and comment content (register and update) are auto-reported when the detection of the write is reportable; a disabled detection writes and deletes nothing; the auto-report reflect rules, under which a clean re-edit removes the auto-report, dated by the detection time, the time of the write rather than of its handling; nothing is blocked or given Hidden processing |
| `documents/policy/prohibited-word-auto-report-policy.md` | New §3.2 Timing (`MemberEventListener`) | After-commit asynchronous handling in the `adminSemaphore` bulkhead, and a timed-out detection dropped without retry |
| `documents/policy/prohibited-word-auto-report-policy.md` | §4 Glossary | The terms §3 uses among **Bulkhead** and **Hidden processing** |

**From step 10** (§3.3.2): The new abuse-report policy holds the separation of auto-reports from abuse reports (§1), the
admin decision that no auto marking or unmarking changes (§2), and the dashboard and auto-report terms (§3), and its
header states that no flow writes an auto-report.

**From step 11** (§3.3.1): The auto-report policy's header states that no listener handles the inspected events, §2
holds the inspected event publishing, and §3 is its Glossary.

---

## 4. Technical Details

### 4.1 Handlers

- `MemberEventListener` declares its constructor explicitly, so the new dependencies (`ProhibitedWordHolder`,
  `AutoReportRepository`, the post and comment existence checks) are added to it by hand.
- The `adminSemaphore` timeout of `acquireAndProcess` is `app.semaphore.datasource.bulkhead.admin.timeout-ms`, and
  `acquireAndProcess` logs a task failure.
- The overloads follow the existing `reflectReportDashboard(PostAbuseReportEvent)` and
  `reflectReportDashboard(CommentAbuseReportEvent)`, which share one name across event types.
- An event with empty matches is detected like any other rather than reflected as clean directly, so the kill switch
  stops it too.
- Detection runs before any transaction, so a disabled detection stops without opening one.
- A reportable or clean detection is dated by its detection time, the event's creation time, so a late-handled event
  keeps the time of its write. A clean detection is reflected too, so that a re-edit below the threshold or without
  matches removes the earlier auto-report. A missing target writes nothing and is logged.

**From step 10** (§3.3.1): The reflect rules drop a detection older than the stored auto-report, and a clean detection
deletes the auto-report and an auto-only row.

**From step 11** (§4.1, §4.4): Each event carries the creation time taken at its publish site and `matches`, one list
per text (a post's title and body, or a comment's content), which are all empty only for an update without matches;
`detectProhibitedWord` takes `matches` as it is.

---

## 5. Other Implementation Requirements

- When the step is done, a published post with a severe prohibited word creates an auto-detected dashboard row, and a
  post with a single severity-2 prohibited word creates none; re-editing the first post without prohibited words
  deletes its auto-only row.
