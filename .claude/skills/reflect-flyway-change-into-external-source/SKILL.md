---
name: reflect-flyway-change-into-external-source
description: Detects unpushed Flyway migration and JPA entity changes, then reflects their table-column and default-value facts into the Confluence `테이블 정의서` pages.
disallowed-tools: Edit(/.claude/skills/reflect-flyway-change-into-external-source/SKILL.md)
---

# Preconditions

- This skill does no work itself beyond asking the user: it invokes the sub-skills below via the Skill tool, each of
  which runs in its own subagent, and reads only the handoff file defined in
  @.claude/skills/reflect-flyway-change-into-external-source/run-file-format.md.
- Sub-skills:
  - `reflect-flyway-change-into-external-source-draft` — derives the page edits and writes the run files.
  - `reflect-flyway-change-into-external-source-revise` — applies a revision request to the pending edits.
  - `reflect-flyway-change-into-external-source-apply` — applies the approved edits, then records them.

# Workflow

1. Invoke `reflect-flyway-change-into-external-source-draft`, passing as its arguments every answer the user gave to a
   `DECISION NEEDED` question and every revision request that returned `REVISION FAILED` in this run, if any. Handle the
   first line of its result:
   - `NO TARGET SOURCES`: terminate, reporting an empty target set.
   - `ALREADY REFLECTED`: report the dropped sources and why, then terminate.
   - `DECISION NEEDED`: ask each listed question via AskUserQuestion, then repeat this step.
   - `DRAFT FAILED`: report the cause, then terminate.
   - `DRAFT READY`: continue.
2. Read the handoff file. Show the user its `# Review` and get explicit approval via AskUserQuestion. Any answer other
   than approval is a revision request.
3. For a revision request, invoke `reflect-flyway-change-into-external-source-revise` with the request as its arguments,
   then handle the first line of its result:
   - `REVISION READY`: return to step 2.
   - `REVISION FAILED`: return to step 1.
4. Invoke `reflect-flyway-change-into-external-source-apply`, then report its result, with the handoff file's
   `# Document Errors` read in step 2 in a separate section.

# Termination

- If a sub-skill returns a result whose first line is not one listed for it above, report that result as-is and
  terminate.
- Apply nothing that the user did not approve.
