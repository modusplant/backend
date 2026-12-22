# Abuse Report Policy

Policy that defines how reported posts and comments are collected and displayed on the abuse-report dashboards, and how
an admin's decision on them holds.

Applies to every post and comment reported by an abuse report or an auto abuse report, from the report to the admin's
review.

---

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-post-term.md`

---

## 1. Dashboard Rows

- **One row per target**: One dashboard row collects the abuse reports and the auto abuse report of one post or comment,
  so an admin reviews each target once.
- **First abuse report**: The first abuse report on a target without a dashboard row adds one that is unchecked, counts
  one abuse report, and takes the report time of that report as both its first and its last report time.
- **Later abuse report**: Each later abuse report on a target increases the report count of its dashboard row by one,
  and its report time becomes the last report time of the row.
- **Separate auto abuse report**: An auto abuse report never changes the report count, the first report time, or the
  last report time of an existing dashboard row.
- **Auto marking**: Writing an auto abuse report gives the dashboard row of its target auto marking, and deleting it
  gives a dashboard row with abuse reports auto unmarking.
- **Auto-only row**: An auto abuse report on a target without a dashboard row adds one that is unchecked, has auto
  marking, and has neither a first nor a last report time.
- **First abuse report on an auto-only row**: The first abuse report on the target of an auto-only row sets both the
  first and the last report time of the row.

---

## 2. Admin Decision

- **Decision by admin only**: Only an admin's dismissal or approval changes the status of a dashboard row.
- **Kept decision**: A later abuse report, an edit of the target, auto marking, or auto unmarking never changes the
  status of a dashboard row.
- **Deleted auto-only row**: An auto-only row is deleted with its auto abuse report whatever its status, because nothing
  is left to review.
- **Decision time**: Each dismissal or approval records its own time on the dashboard row, and a row that no admin has
  decided on has no decision time.

---

## 3. Dashboard Display

- **Draft indication**: The dashboard tells whether a reported post is published, because a draft can also be reported
  by an auto abuse report.
- **Auto detection display**: The dashboard tells whether a row has auto marking and, if so, the analysis time of its
  latest reportable analysis.
- **Report times of an auto-only row**: An auto-only row is displayed without report times.
