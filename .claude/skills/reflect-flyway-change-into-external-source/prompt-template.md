# Fetch Prompt

````markdown
# Prompt

Fetch the Confluence pages under Resources and extract their listed table sections into their section files.

Workflow, per page:
1. Fetch the page with `getConfluenceContent`, with `content_format` `html` and `detail` `full`.
2. Take the response file: the file the response was saved to, if it was saved to a file; otherwise the page's raw
   file, after writing the response JSON to it as-is.
3. From the project root, run
   `python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/extract_confluence_table_section.py --tables <page's tables, comma-separated> --output <absolute path of the page's section file> --source`
   followed by one space and the response file's absolute path, and confirm it prints `EXTRACTED`.

# Resources

- Page locator: <absolute path of .claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md>
  (page ids in its `## Pages` table, cloudId in its `## Location`)
- Pages, each with its tables, section file (output), and raw file (output):
  - <page-slug>: tables `<table>,...`; section file
    <absolute path of .claude/temp/reflect-flyway-change-into-external-source__<page-slug>.html>; raw file
    <absolute path of .claude/temp/reflect-flyway-change-into-external-source__<page-slug>.raw.json>
````

# Apply Prompt

````markdown
# Prompt

Apply the approved edits in each page's edits file under Resources to its Confluence page.

Workflow, per page:
1. Take the snapshot token from the first line of the page's section file, `snapshotToken<TAB><token>`.
2. Call `updateConfluenceContent` once, with `edits` set to the JSON array in the page's edits file as-is and
   `snapshotToken` set to that token, without `body`.
3. Fetch the page with `getConfluenceContent`, with `content_format` `html` and `detail` `full`, unless step 2's
   response contains the page body. Take the response file: the file the response was saved to, if it was saved to a
   file; otherwise the page's raw file, after writing the response JSON to it as-is.
4. From the project root, run
   `python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/extract_confluence_table_section.py --tables <page's tables, comma-separated> --output <absolute path of the page's section file> --source`
   followed by one space and the response file's absolute path, and confirm it prints `EXTRACTED`.
5. Confirm the section file contains every node the page's edits file inserts or replaces, in the edits file's order
   among nodes inserted after the same node, and none of the nodes it deletes.

# Resources

- Page locator: <absolute path of .claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md>
  (page ids in its `## Pages` table, cloudId in its `## Location`)
- Pages, each with its tables, edits file (input), section file (input, then output), and raw file (output):
  - <page-slug>: tables `<table>,...`; edits file
    <absolute path of .claude/temp/reflect-flyway-change-into-external-source__<page-slug>.edits.json>; section file
    <absolute path of .claude/temp/reflect-flyway-change-into-external-source__<page-slug>.html>; raw file
    <absolute path of .claude/temp/reflect-flyway-change-into-external-source__<page-slug>.raw.json>
````
