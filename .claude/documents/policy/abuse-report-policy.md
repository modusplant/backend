# Abuse Report Policy

Policy that defines how reported posts and comments are collected and displayed on the abuse-report dashboards, when an
auto abuse report is overwritten, kept, or deleted, and how an admin's decision on a reported post or comment holds.

Applies to every post and comment reported by an abuse report or an auto abuse report, from the report to the admin's
review.

---

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`
- `.claude/documents/term/data-deletion-term.md`

---

## 1. Dashboard Rows

- **Soft-deleted post**: A soft-deleted post and its comments get neither an abuse report nor an auto abuse report, but
  the dashboard rows that they already have are kept and can still be decided on.
- **One row per target**: One dashboard row collects the abuse reports and the auto abuse report of one post or comment,
  so an admin reviews each target once.
- **Separate auto abuse report**: An auto abuse report never changes the report count, the first report time, or the
  last report time of an existing dashboard row.
- **Effect on the dashboard row**: An abuse report or an auto abuse report changes the dashboard row of its target as
  follows.

| Event | Dashboard row of the target | Effect |
|---|---|---|
| Abuse report | None | Adds a row that is unchecked, counts one abuse report, and takes the report time of the abuse report as both its first and its last report time |
| Abuse report | Auto-only row | Increases the report count of the row from zero to one, and sets both its first and its last report time to the report time of the abuse report |
| Abuse report | Row with abuse reports | Increases the report count of the row by one, and sets its last report time to the report time of the abuse report |
| Writing of an auto abuse report | None | Adds a row that is unchecked, counts zero abuse reports, has auto marking, and has neither a first nor a last report time |
| Writing of an auto abuse report | Any row | Gives the row auto marking |
| Deletion of an auto abuse report | Row with abuse reports | Gives the row auto unmarking |

---

## 2. Auto Abuse Report

- **Report overwrite**: A new auto abuse report of a target overwrites the stored one.
- **Report retention**: After a clean analysis, the server leaves a stored auto abuse report as it is when the saved
  text holds a mask character, because the inspection of an update finds no match in a mask that an earlier save put
  in place of prohibited words, so a clean analysis does not show that the author removed them.
- **Report deletion**: After a clean analysis, the server deletes the stored auto abuse report when the saved text holds
  no mask character.
- **Outdated analysis**: After an analysis whose analysis time is earlier than that of the stored auto abuse report, the
  server changes nothing.
- **Deleted target**: A post or comment that no longer exists gets no auto abuse report.

---

## 3. Admin Decision

- **Decision by admin only**: Only an admin's dismissal or approval changes the status of a dashboard row.
- **Kept decision**: A later abuse report, an edit of the target, auto marking, or auto unmarking never changes the
  status of a dashboard row.
- **Deleted auto-only row**: An auto-only row is deleted with its auto abuse report whatever its status, because nothing
  is left to review.
- **Decision time**: Each dismissal or approval records its own time on the dashboard row, and a row that no admin has
  decided on has no decision time.

---

## 4. Dashboard Display

- **Draft indication**: The dashboard tells whether a reported post is published, because a draft can also be reported
  by an auto abuse report.
- **Deletion of a reported post**: The dashboard tells whether a reported post is soft-deleted.
- **Deletion of a reported comment**: The dashboard tells whether a reported comment is deleted and, if so, its
  deletion type. It also tells whether the post of the comment is soft-deleted.
- **Unknown deletion**: When a reported post or comment is no longer stored, the dashboard shows whether it is deleted
  as unknown, and shows no deletion type for a comment, because only the stored post or comment tells them.
- **Unknown author**: When a reported post or comment is no longer stored, the dashboard shows no nickname of its
  author, and shows whether the author has withdrawn as unknown, because only the stored post or comment tells who the
  author is.
- **Auto-detection display**: The dashboard tells whether a row has auto marking and, if so, the analysis time of its
  latest reportable analysis.
- **Report times of an auto-only row**: An auto-only row is displayed without report times.
