# Prohibited Word Abuse Report Terms

Terms of the reports on posts and comments for admin review, by members or by the prohibited-word analysis, and the
areas that use them.

---

## 1. Glossary

- **Abuse report**: a report that a member submits on a post or comment for admin review, as distinct from an auto
  abuse report.
- **Analysis time**: the time at which a prohibited-word analysis produces its result, which is later than the save of
  the write it inspects.
- **Auto abuse report**: a report that the prohibited-word analysis writes for admin review when a write of its target
  contains prohibited words severe enough to report, and keeps until a later write contains no such words and its saved
  text holds no `*`, stored in `comm_post_auto_abu_rep` or `comm_comment_auto_abu_rep`.
- **Auto marking, auto unmarking**: setting `is_auto_detected` to true and `auto_detected_at` to the analysis time on a
  dashboard row, or `is_auto_detected` to false and `auto_detected_at` to null.
- **Auto-only row**: a dashboard row without abuse reports, which only an auto abuse report put on the dashboard.
- **Dashboard row**: one row of `comm_post_abuse_report_dashboard` or `comm_comment_abuse_report_dashboard`, which the
  admin reviews per target.
