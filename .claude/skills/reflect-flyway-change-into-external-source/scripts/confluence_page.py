#!/usr/bin/env python3
"""Extract table sections from a saved Confluence MCP response.

Commands:
  extract --source <response-file> --tables <table>[,<table>...] --output <section-file>

The source is a getConfluenceContent or updateConfluenceContent response as JSON, holding the page HTML at
data.body.value. The output's first line is `snapshotToken<TAB><token>` (`-` when the response has none); each
following line is one requested table's section, from its <h1> up to the next <h1>, in page order, with every
data-local-id kept.

Output lines on stdout are tab-separated and start with EXTRACTED or ERROR.
"""
import argparse
import json
import re
import sys
from pathlib import Path

EXIT_ERROR = 1

NO_TOKEN = "-"
HEADING_START = re.compile(r"<h1[\s>]")
HEADING = re.compile(r"<h1[^>]*>(.*?)</h1>", re.DOTALL)
TAG = re.compile(r"<[^>]+>")
TABLE_NAME = re.compile(r"\(([a-z0-9_]+)\)\s*$")


class ExtractError(Exception):
    pass


def load_response(source):
    path = Path(source)
    if not path.is_file():
        raise ExtractError(f"missing file {path}")
    try:
        data = json.loads(path.read_text(encoding="utf-8"))["data"]
        body = data["body"]["value"]
    except (json.JSONDecodeError, KeyError, TypeError) as exception:
        raise ExtractError(f"not a Confluence content response {path}: {exception}") from exception
    return data.get("snapshotToken") or NO_TOKEN, body


def split_sections(body):
    starts = [match.start() for match in HEADING_START.finditer(body)]
    sections = {}
    for index, start in enumerate(starts):
        end = starts[index + 1] if index + 1 < len(starts) else len(body)
        section = body[start:end]
        heading = HEADING.match(section)
        if heading is None:
            continue
        name = TABLE_NAME.search(TAG.sub("", heading.group(1)).strip())
        if name is not None:
            sections[name.group(1)] = (start, section)
    return sections


def extract(source, tables, output):
    token, body = load_response(source)
    sections = split_sections(body)
    missing = [table for table in tables if table not in sections]
    if missing:
        raise ExtractError(f"tables not on page: {','.join(missing)}")
    ordered = sorted((sections[table] for table in tables), key=lambda item: item[0])
    lines = [f"snapshotToken\t{token}"] + [section for _, section in ordered]
    Path(output).write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"EXTRACTED\t{output}\t{','.join(tables)}")


def main():
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    extract_parser = commands.add_parser("extract")
    extract_parser.add_argument("--source", required=True)
    extract_parser.add_argument("--tables", required=True)
    extract_parser.add_argument("--output", required=True)
    arguments = parser.parse_args()
    tables = list(dict.fromkeys(table.strip() for table in arguments.tables.split(",") if table.strip()))
    try:
        extract(arguments.source, tables, arguments.output)
    except ExtractError as exception:
        print(f"ERROR\t{exception}")
        sys.exit(EXIT_ERROR)


if __name__ == "__main__":
    main()
