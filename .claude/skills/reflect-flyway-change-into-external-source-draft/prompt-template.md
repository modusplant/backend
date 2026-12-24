# Prompt

Fetch the Confluence pages under Resources and extract their listed table sections into their section files.

Workflow, per page:
1. Fetch the page with `getConfluenceContent`, with `content_format` `html` and `detail` `full`.
2. Take the response file: the file the response was saved to, if it was saved to a file; otherwise the page's raw
   file, after writing the response JSON to it as-is.
3. From the project root, run
   `python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/extract_confluence_table_section.py --tables "<page's tables, comma-separated>" --output <absolute path of the page's section file> --source`
   followed by one space and the response file's absolute path, and confirm it prints `EXTRACTED`.
4. If step 3 prints `ERROR` with `tables not on page:` and names only dropped tables and old names of renamed tables of
   the page, run its command once more with these changes, and confirm it prints `EXTRACTED`:
   - In `--tables`, leave out each named dropped table, and replace each named old name with its new name.
   - Add `--removed-tables "<every named table, comma-separated>"` before `--output`.

   In the summary, name those dropped tables as already removed from the page, and those renamed tables, by old and new
   name, as already renamed on the page.

# Resources

- Page locator: <absolute path of .claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md>
  (page ids in its `## Pages` table, cloudId in its `## Location`)
- Pages, each with its tables, dropped tables (those of its tables whose section is to be removed), renamed tables
  (those of its tables whose section heading is to be renamed), section file (output), and raw file (output):
  - <page-slug>: tables `<table>,...`; dropped tables `<table>,...` or `none`; renamed tables
    `<old-table>` → `<new-table>`, ... or `none`; section file
    <absolute path of .claude/temp/reflect-flyway-change-into-external-source__<page-slug>.html>; raw file
    <absolute path of .claude/temp/reflect-flyway-change-into-external-source__<page-slug>.raw.json>
