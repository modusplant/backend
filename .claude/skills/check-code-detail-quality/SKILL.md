---
name: check-code-detail-quality
description: Checks the unpushed changes under src/main/ against .claude/rules/convention/code/main-convention.md and each document under .claude/documents/policy/, with one Haiku subagent per document, then returns either a pass or a rejection with the aggregated reasons.
---

# Preconditions

- This skill is read-only: it reads source under `src/main/java/`, the Standard Documents, and git metadata, and writes
  nothing.
- This skill runs in the current conversation, so keep its context use small: do not read a Standard Document or source
  here, and do not print the list of the Target Classes.

# Target Classes

- Every `.java` class under `src/main/java/` not yet pushed to the remote, resolved per
  @.claude/documents/guide/git-command-usage-guide.md section 1 with pathspec `'src/main/java/*.java'` and
  `--name-only`.
- Only count the classes here, with the output of the two commands piped to `wc -l`; each subagent lists them itself.
- Termination: if the union is empty, terminate the skill immediately with an empty target set.

# Standard Documents

- `.claude/rules/convention/code/main-convention.md`
- Every `.md` file directly under `.claude/documents/policy/`

# Workflow

1. Count the Target Classes.
2. Resolve the paths of the Standard Documents.
3. Launch one subagent per Standard Document with the Agent tool, all in a single message so they run in parallel
   (`subagent_type: Explore`, `model: haiku`; no `fork`, no `isolation`). Each prompt carries:
   - the two git commands that resolve the Target Classes, with the instruction to run them and read the actual changes,
     including the whole content of an untracked class
   - the instruction to read its one Standard Document in full, and the documents that its `Parent Document` section
     names only to understand the terms it uses, then judge the changes against each rule in the Standard Document that
     the changes fall under, treating a rule no change falls under as satisfied
   - the reply format of step 4
4. Each subagent replies with exactly one of:
   - `PASS` — the changes satisfy every rule. The reply is this single word, with no summary or reason.
   - `REJECT` — followed by every violation grouped under the name of the section it fails, each with its
     `file_path:line`, the requirement it fails, and what is missing or wrong, as specifically as possible.
5. Wait until every subagent has replied, even when the replies arrive in later turns, and give no verdict before then.
   If a subagent ends without a reply in the format of step 4, terminate the skill without a verdict and report which
   Standard Document was not checked.
6. Return:
   - `QUALITY CHECK PASSED` alone, if every reply is `PASS`.
   - `QUALITY CHECK REJECTED`, followed by the violations of every `REJECT` reply grouped by Standard Document, then by
     section, otherwise.
