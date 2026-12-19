# Prohibited Word Policy

Policy that defines what in user input matches a prohibited word, how matched input is handled, and when the matches of
a write lead to an auto abuse report.

Applies to the titles and bodies of posts, the contents of comments, the introductions of member profiles, and the
nicknames that users submit.

---

## Parent Document

- `.claude/documents/term/text-normalization-term.md`
- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`

---

## 1. Matching

- **Single dictionary**: Every inspection uses the same prohibited words and allowed words.
- **Dictionary change**: A change to the prohibited words or the allowed words takes effect at the next application
  startup.
- **Keystroke spelling**: A prohibited word whose lightly normalized text holds a Hangul character also matches its
  Hangul typed as Dubeolsik keystrokes on Latin keys (`tlqkf` for `시발`). A prohibited word without a Hangul character
  does not match this way, because reading its Latin letters as Dubeolsik keystrokes gives Hangul that a text can hold
  without the prohibited word.
- **Line-initial spelling**: The first letters of the lines that hold a letter, read in the lightly normalized view,
  match a prohibited word of 2 or more characters when they spell its lightly normalized text exactly, without the
  normalization of the other views (`- 시원` and `- 발코니` on two lines match `시발`). A prohibited word of 1 character
  does not match this way, because it would match the first letter of any line that starts with it.
- **Shortened spelling**: A prohibited word does not match through a spelling that lacks some of its visible characters,
  because such a spelling also appears in texts without the prohibited word (`씨8`, which writes `씨발` with `8` for `발`,
  does not match `씨앗` through the `씨` left when `8` is removed).
- **Allowed word**: A prohibited word inside an allowed word does not match.

---

## 2. Filtering Targets

- **Masked input**: The title and body of a post, the content of a comment, and the introduction of a member profile are
  masked whenever they are submitted.
- **Rejected input**: A nickname that contains a prohibited word of any severity is rejected at sign-up, at a profile
  change, and when a user checks whether the nickname is already in use.
- **Stored nickname**: A stored nickname is not inspected again when it is read, so a change to the prohibited
  words or the allowed words never makes it unreadable.
- **Uninspected input**: User input outside the scope of this policy is stored without an inspection.

---

## 3. Masking

- **Mask replacement**: Each run of overlapping or adjacent matches, whitespace inside it included, is replaced with one
  mask of mask characters.
- **Mask length**: A mask is as long as the keywords matched in its run are in total, up to 3 characters (`🖕` → `*`,
  `시.발` → `**`, `시 발` → `**`, `시발바보` → `***`).
- **Shared keyword length**: Prohibited words that match through one keyword at one place add the length of the keyword
  to a mask once (two prohibited words that both match `시.발` through the keyword `시발` give `**`, not `***`).
- **Mask length cap**: A mask is never longer than the run it replaces, so masking never pushes a text over a length
  limit that the submitted text meets.
- **Line-initial exclusion**: A match formed by the first letters of lines is not masked and adds no length to a mask.
- **No rejection by masking**: Masking never rejects the request that submits the text.

---

## 4. Analysis

- **Analyzed write**: The creation of a post or a comment is analyzed when its text has a match, and every update of
  one is analyzed with or without a match.
- **Score**: The score of an analysis is the sum of the severities of the prohibited words that the inspection of the
  write found in the submitted text, because masking replaces matches in the saved text.
- **Shared occurrence**: Prohibited words that match through one keyword at one place of one text add only the largest
  of their severities to the score, so one occurrence counts once.
- **Line-initial score**: A match formed by the first letters of lines counts toward the score of an analysis,
  although it is not masked.
- **Score of a post**: The title and body of one post add to the score of one analysis, but each is matched
  on its own, so a prohibited word split between them does not match.
- **Threshold**: The threshold of the score of an analysis is 3.
- **Score limit**: The score of an analysis is summed only up to 30, so a score of 30 tells that the limit was reached,
  not the full sum.
- **Kill switch**: Analysis can be turned off on its own. While it is off, a write neither adds nor removes an auto
  abuse report, and user input is still masked or rejected.

---

## 5. Auto Abuse Report

- **Write unaffected by analysis**: An analysis never blocks, delays, reverts, or hides the post or comment it analyzes.
- **Report overwrite**: A new auto abuse report of a target overwrites the stored one.
- **Report retention**: After a clean analysis, the server leaves a stored auto abuse report as it is when the saved
  text holds a mask character, because the inspection of an update finds no match in a mask that an earlier save put
  in place of prohibited words, so a clean analysis does not show that the author removed them.
- **Report deletion**: After a clean analysis, the server deletes the stored auto abuse report when the saved text holds
  no mask character.
- **Outdated analysis**: After an analysis whose analysis time is earlier than that of the stored auto abuse report, the
  server changes nothing.
- **Deleted target**: A post or comment that no longer exists gets no auto abuse report.
