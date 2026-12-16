# Abuse Report Policy

Policy that defines how reported posts and comments are collected on the abuse-report dashboards, and how an admin's
decision on them holds.

Applies to every flow that reports a post or comment for admin review, by an abuse report or an auto abuse report, from
the write or report that starts it to the admin's review. No flow writes an auto abuse report.

---

## 1. Dashboard Rows

- One dashboard row per target, a post or comment, collects its abuse reports and its auto abuse report, so an admin
  reviews one row per target.
- A dashboard row is based on abuse reports, so by default a new row stands for its first abuse report: it is inserted
  in `UNCHECKED` with `report_count = 1`, the time of that report in both `first_reported_at` and `last_reported_at`,
  and no auto marking. Each later abuse report increments `report_count` and sets `last_reported_at`.
- An auto abuse report is stored apart from abuse reports and never changes `report_count`, `first_reported_at`, or
  `last_reported_at` of an existing row.
- An auto-only row is the exception to the default: it is inserted in `UNCHECKED` with an explicit `report_count = 0`,
  null `first_reported_at` and `last_reported_at`, and auto marking. Its first abuse report also sets
  `first_reported_at`.

---

## 2. Admin Decision

- Only an admin's dismiss (`DISMISSED`) or approve (`BLINDED`) changes the status of a dashboard row. A later abuse
  report, edit of the target, auto marking, or auto unmarking never changes it.
- An auto-only row is the exception to keeping the decision: when its auto abuse report is deleted because the latest
  write of the target is no longer severe enough to report, the row is deleted with it, whatever its status, because
  nothing is left to review.
- Each dismiss or approve also sets `status_changed_at` to its own time. It is null on a row with no recorded status
  change.

---

## 3. Glossary

- **Abuse report**: A report that a member submits on a post or comment for admin review, as distinct from an auto
  abuse report
- **Dashboard row**: One row of `comm_post_abuse_report_dashboard` or `comm_comment_abuse_report_dashboard`, which the
  admin reviews per target
- **Auto abuse report**: A report that the prohibited-word detection writes for admin review while the latest write of
  its target contains prohibited words severe enough to report, stored in `comm_post_auto_abu_rep` or
  `comm_comment_auto_abu_rep`
- **Auto-only row**: A dashboard row without abuse reports, which only an auto abuse report put on the dashboard
- **Detection time**: The time at which a prohibited-word detection produces its result, which is later than the save of
  the write it inspects
- **Auto marking, auto unmarking**: Setting `is_auto_detected` to true and `auto_detected_at` to the detection time on a
  dashboard row, or `is_auto_detected` to false and `auto_detected_at` to null
