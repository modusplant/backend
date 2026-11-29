#!/usr/bin/env python3
"""Draft Korean labels for names missing from this skill's glossary/*.tsv files.

Usage:
  draft_glossary_label.py table <table>...
  draft_glossary_label.py column <table> <column>...

Output lines are tab-separated and start with FOUND, DRAFT, or ERROR.
"""
import re
import sys

# 스킬이 정해진 경로 밖에 쓰지 않도록, 공통 모듈의 바이트코드 캐시(__pycache__/)를 만들지 않는다.
sys.dont_write_bytecode = True

from glossary_label_store import GlossaryError, column_label, load, run_command, table_label


def translate(name, scope):
    """Greedy longest-match of underscore-separated fragments against the token table."""
    tokens = {}
    for token, token_scope, korean in load("token"):
        if token_scope in ("", scope):
            tokens.setdefault(token, korean)
    fragments = name.split("_")
    words, unresolved = [], []
    index = 0
    while index < len(fragments):
        for end in range(len(fragments), index, -1):
            candidate = "_".join(fragments[index:end])
            if candidate in tokens:
                words.append(tokens[candidate])
                index = end
                break
        else:
            words.append(f"?{fragments[index]}")
            unresolved.append(fragments[index])
            index += 1
    return " ".join(words), unresolved


def match_pattern(column):
    for pattern, korean in load("pattern"):
        regex = "^" + re.escape(pattern).replace(re.escape("<x>"), "(.+)") + "$"
        found = re.match(regex, column)
        if found:
            return pattern, korean, found.group(1)
    return None, None, column


def draft_table(tables):
    rows = load("table")
    for table in tables:
        label = table_label(rows, table)
        if label is not None:
            print(f"FOUND\t{table}\t{label}")
            continue
        candidate, unresolved = translate(table, "table")
        print(f"DRAFT\t{table}\t{candidate}\tunresolved={','.join(unresolved)}")


def draft_column(table, columns):
    rows = load("column")
    for column in columns:
        label = column_label(rows, table, column)
        if label is not None:
            print(f"FOUND\t{table}\t{column}\t{label}")
            continue
        pattern, korean, stem = match_pattern(column)
        stem_label, unresolved = translate(stem, "column")
        candidate = korean.replace("<x>", stem_label) if pattern else stem_label
        print(f"DRAFT\t{table}\t{column}\t{candidate}\tpattern={pattern or ''}\tunresolved={','.join(unresolved)}")


def run(arguments):
    if len(arguments) < 2:
        raise GlossaryError("usage: see the module docstring")
    kind, rest = arguments[0], arguments[1:]
    if kind == "table":
        draft_table(rest)
    elif kind == "column" and len(rest) >= 2:
        draft_column(rest[0], rest[1:])
    else:
        raise GlossaryError("usage: see the module docstring")


if __name__ == "__main__":
    run_command(run)
