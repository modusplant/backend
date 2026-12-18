# Prompt

Apply the reflected-change files under Resources to their Notion pages.

Workflow, per reflected-change file:
1. Resolve the data source of the database whose title equals `Target Notion Database:`, once per database across
   all files; if several databases have that title, take the one under `API 명세`. Query the `Method` and `URI`
   properties of that data source's rows, also once per database, and match the rows whose `Method` and `URI`, ignoring
   any query string in `URI`, equal `Target Endpoint:` or, if present, `Previous Endpoint:`. Never guess a page or
   reuse a page URL from a prior run.
   - One match: use that page, even if `Notion Page State:` is `New (create)`.
   - No match and `New (create)`: create the page in that database with `기능` (the title) set to `New Page Title:` and
     `Method` and `URI` set from `Target Endpoint:`.
   - Any other case: change nothing for this file, report its endpoint and the number of matches in the summary, and go
     on with the next file.
2. Fetch an existing page's current content before editing; `document-format.md` never substitutes for it.
3. If `Previous Endpoint:` is present, set the page's `Method` and `URI` from `Target Endpoint:`, keeping any query
   string in `URI`, and replace the previous endpoint with it wherever the page's request examples show it.
4. Beyond step 3, insert or replace only what `## Notion Content` specifies, positioned per `document-format.md`'s
   skeleton order; touch no other section beyond the structural (non-factual) adjustments its Reconciliation Rules
   allow.
5. Follow any exception in `Note:`, if present.
6. Write no fact into Notion that isn't traceable through `## Provenance`.

# Resources

- Canonical page shape: <absolute path of .claude/skills/reflect-api-change-into-notion/document-format.md>
- Reflected-change files, one per page:
  - <absolute path of reflected-change/<RUN_ID>__<db-slug>__<page-slug>.md>
