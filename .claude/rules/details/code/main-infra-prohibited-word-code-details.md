---
paths:
  - "src/main/java/kr/modusplant/infrastructure/prohibitedword/**"
---

# Main Infra Prohibited Word Details

## Parent Document

- `.claude/documents/term/text-normalization-term.md`
- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/policy/abuse-report-policy.md`

---

## 1. Matching

- **Token alignment**: In the aggressively normalized, syllable normalized, and keystroke normalized views, a match that
  spans whitespace is kept only when it starts at the start of a token and ends at the end of a token (`시발` matches in
  `시 발 놈`, not in `검사 시 발생`).
- **ASCII lowercase run**: In the keystroke normalized view, a match is kept only when it covers each sequence of
  consecutive ASCII lowercase letters of the lightly normalized text that it overlaps (`시발` does not match in
  `atlqkfb`).
- **View priority**: Overlapping matches of the same prohibited word in several views count once, and the declaration
  order of `TextNormalizationType` decides which view's match is kept.
- **Trie per search**: Each search creates its own `CharsTrie` from the serialized trie, because a `CharsTrie` holds its
  walk state.

---

## 2. Accepted Gaps

- A mask character that the author typed for another purpose (`3*4`) also keeps a stored auto abuse report. It never
  creates one.
- A reportable analysis is reflected even when its analysis time is earlier than that of a clean analysis that has
  already deleted the stored auto abuse report, because no stored auto abuse report is left to compare with.
- When the analyses of two writes of one target finish in the reverse order of the writes, the analysis of the earlier
  write has the later analysis time. Its result then replaces that of the later write, and the auto abuse report of the
  target holds the result of the earlier write until the next write of the target is analyzed.
