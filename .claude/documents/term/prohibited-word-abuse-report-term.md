# Prohibited Word Abuse Report Terms

Terms of prohibited words, of the analysis that weighs them, and of the reports on posts and comments for admin review.

---

## Parent Document

- `.claude/documents/term/data-deletion-term.md`
- `.claude/documents/term/text-normalization-term.md`

---

## 1. Glossary

- **Abuse report** (수동 신고): a report that a member submits on a post or comment for admin review, as distinct from
  an auto abuse report.
- **Allowed word** (허용된 말): a normal word that contains a prohibited word (`시발점`).
- **Analysis** (분석): the process that scores the matches that the inspection of one write found, and decides by the
  score whether the write gets an auto abuse report.
- **Analysis time** (분석 시점): the time at which an analysis produces its result, which is later than the save of the
  write it analyzes.
- **Approval** (신고 승인): the decision that accepts the report on a post or comment and makes a post abuse-report
  deletion or a comment abuse-report deletion of it.
- **Auto abuse report** (자동 신고): a report that the server, not a member, writes on a post or comment for admin review
  after a reportable analysis.
- **Auto marking** (자동 신고 표시), **auto unmarking** (자동 신고 표시 해제): recording on a dashboard row that its target has an
  auto abuse report, with the analysis time, or removing that record.
- **Auto-only row** (자동 신고 전용 행): a dashboard row without abuse reports, which only an auto abuse report put on the
  dashboard.
- **Dashboard row** (대시보드 행): the entry of one post or comment on the abuse-report dashboard, which the admin reviews.
- **Decision** (결정): an admin's approval or dismissal of a dashboard row, whether abuse reports or only an auto abuse
  report put the row on the dashboard.
- **Decision time** (결정 시점): the time at which an admin makes a decision.
- **Dismissal** (신고 반려): the decision that rejects the report on a post or comment and undoes the comment
  abuse-report deletion of a comment, if any.
- **Inspection** (검사): the process that finds the prohibited words in a text that a user submits.
- **Keyword** (키워드): a normalized spelling of a prohibited word or an allowed word, which is searched for in the
  normalized forms of a text; an obfuscated spelling matches the keyword it stands for (`시.발` matches the keyword `시발`).
- **Mask character** (마스크 문자): `*`, which masking saves in place of a matched prohibited word.
- **Masking** (마스킹): the process that replaces the prohibited words that an inspection found in a text with mask
  characters.
- **Match** (매치): an occurrence of a prohibited word that an inspection finds in a text through one of its keywords;
  a prohibited word matches a text when an inspection finds such an occurrence.
- **Normal word** (일반 단어), **normal text** (일반 텍스트): a word or a text that does not mean any prohibited word, even when
  it contains the spelling of one (`시발점`, `5개년`).
- **Prohibited word** (금지된 말): a string registered for an inspection to find: a profanity, a sexual term, or a
  non-verbal string that stands for one.
- **Report time** (신고 시점): the time at which an abuse report is saved; an auto abuse report has none.
- **Reportable analysis** (자동 신고 가능 분석), **clean analysis** (자동 신고 청소 분석): an analysis whose score reaches the
  threshold, or one whose score stays below it.
- **Severity** (심각도): the weight of one prohibited word in the score of an analysis, 1 or more.
