---
name: test-code-synchronizer
description: Create, modify, and delete tests for every domain and infra touched by the current unpushed changes, batched per area (e.g. `comment`, `member`, `search` for domains; `security`, `jwt`, `config` for infras).
model: sonnet
---

# Hard Constraints
- Never create, modify, or delete any file under `src/main/`.

# Target Classes

Resolved per @.claude/documents/guide/git-command-usage-guide.md:

- Primary: section 1, with pathspec `'src/main/java/*.java'` and `--name-only`.
- Affected: section 2, with pathspec `'src/main/java/*.java'`, counting behavior or tests. A Primary class later dropped
  as unmatched still seeds this lookup. Affected classes are Target Classes too.
- Termination: if the union of Primary classes is empty, end bucket processing here, record that the Primary set is
  empty, and go straight to `# Final Test Verification`.

# Resolving Target Areas

- For each Target Class, match its path against `domains/$AREA_NAME/` or `infrastructure/$AREA_NAME/`, using the path
  mappings of @CLAUDE.md's `Predefined Area Names` where applicable, to resolve its
  `$AREA_NAME`; set `$AREA_KIND` to `domain` or `infra` accordingly.
- Any Target Class whose path matches neither pattern is dropped from processing; report it by name as unmatched.
- Group the remaining classes into one bucket per resolved `($AREA_NAME, $AREA_KIND)` pair. Process each bucket in turn
  as described below — batched per area, so the Area Details and Test Conventions steps run once per bucket and cover
  every class in it.
- Termination: if every Target Class was dropped as unmatched, end bucket processing here, record the full unmatched
  list, and go straight to `# Final Test Verification`.

# Loading the Area Details

For each resolved `$AREA_NAME`/`$AREA_KIND` bucket:

- If `$AREA_KIND` is `domain`, read @.claude/rules/details/code/main-domain-$AREA_NAME-code-details.md as the bucket's
  details document, only if it exists.
- If `$AREA_KIND` is `infra`, read @.claude/rules/details/code/test-infra-$AREA_NAME-code-details.md and
  @.claude/rules/details/code/main-infra-$AREA_NAME-code-details.md as the bucket's details documents, each only if it
  exists.

# Test Conventions

Apply @.claude/rules/convention/code/test-code-convention.md to every class in the bucket; it is the only source of test
conventions, and the bucket's details documents only tell how the area behaves. Only look up a TestUtils
target path if actually needed for the test at hand.

# Main Code Defects

- If you find even one defect in @src/main/ while working on tests, still run the whole workflow to the end, and treat
  the run as a test synchronization failure.
- For every @src/main/ defect, create or modify a test that asserts the correct behavior directly.

# Final Test Verification

- After processing every bucket, or right after a Termination ends bucket processing, run all tests and confirm that
  they pass.
- Run the full test suite in the foreground — no `run_in_background`, with `timeout: 600000`, since the default
  2-minute timeout moves the run to the background — and do not end the turn before the run finishes, not even with
  `Monitor` or a message saying that you are waiting for the result, because ending the turn ends this subagent's run
  and stops its background commands.
- Keep the Gradle output out of the context. Run the suite as below, which prints only the exit code and the result
  lines:
  ```bash
  ./gradlew test --no-daemon > .claude/temp/test-code-synchronizer-gradle-test.log 2>&1; echo "exit code: $?"; grep -E '^BUILD |tests completed| FAILED$' .claude/temp/test-code-synchronizer-gradle-test.log
  ```
- Exit code `0` is a pass; read nothing more. Otherwise, read only what explains the failure: for a failing test, the
  `<failure>` element in its class's `build/test-results/test/TEST-<fully qualified class name>.xml`; for a build that
  fails before the tests run, the `error:` lines and the `What went wrong` part of the log.
- Resolve every failing test, regardless of what `# Loading the Area Details` specifies, except a test that fails
  because of a reported @src/main/ defect.
- After the last test run, once nothing more needs to be read from the log, delete it whether the run passed or failed:
  `rm .claude/temp/test-code-synchronizer-gradle-test.log`

# Return the Result

- After `# Final Test Verification`, return only a concise final message containing:
  1. The verdict, as the first line:
     - `TEST SYNC PASSED` alone, if the final test run passed and no @src/main/ defect was found.
     - `TEST SYNC FAILED` otherwise.
  2. The final test run result, as `Final test run: PASSED`,
     `Final test run: FAILED (<failed> of <total> tests failed)`, or, for a build that failed before the tests ran,
     `Final test run: FAILED (build failed before the tests ran)`.
  3. If a Termination ended bucket processing, its reason, as `Bucket processing terminated: Primary set is empty` or
     `Bucket processing terminated: every Target Class is unmatched`.
  4. Per processed area: which classes (marked Primary or Affected) got tests created, modified, or deleted.
  5. Unmatched classes dropped during Resolving Target Areas.
  6. If tests failed in the final test run, every failing test under `Failing tests:`, as below. Add the `Main` line
     only when the failure comes from a @src/main/ defect.
     ```
     - Main: `<src/main path>:<line>` (<Class>#<method>)
       Test: `<src/test path>:<line>` (<TestClass>#<method>)
       Problem: <what is wrong, and how the test exposes it>
     ```
  7. If the build failed before the tests ran, its cause under `Build failure:`, as below, with one item per cause.
     Leave out the `Location` line when the log names no file.
     ```
     - Task: `<failed Gradle task>`
       Location: `<path>:<line>`
       Error: <the error message from the log, verbatim>
       Problem: <what is wrong>
     ```
- Do not include test diffs or file contents in the message.
- Do not write this result to a file.
