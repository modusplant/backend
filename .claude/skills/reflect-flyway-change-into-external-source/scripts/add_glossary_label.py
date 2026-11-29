#!/usr/bin/env python3
"""Register Korean labels in this skill's glossary/*.tsv files, never overwriting an existing one.

Usage:
  add_glossary_label.py table <table> <label>
  add_glossary_label.py column <column> <table|-> <label>

Output lines are tab-separated and start with ADDED, EXISTS, or ERROR.
"""
import sys

# 스킬이 정해진 경로 밖에 쓰지 않도록, 공통 모듈의 바이트코드 캐시(__pycache__/)를 만들지 않는다.
sys.dont_write_bytecode = True

from glossary_label_store import (
    GlossaryError,
    append,
    load,
    require_identifier,
    require_label,
    run_command,
    table_label,
)

GENERIC_TABLE = "-"


def add_table(table, label):
    require_identifier(table)
    require_label(label)
    current = table_label(load("table"), table)
    if current is not None:
        print(f"EXISTS\t{table}\t{current}")
        return
    append("table", [table, label])
    print(f"ADDED\t{table}\t{label}")


def add_column(column, table, label):
    require_identifier(column)
    scope = "" if table == GENERIC_TABLE else table
    if scope:
        require_identifier(scope)
    require_label(label)
    rows = load("column")
    current = next((row_label for key, row_scope, row_label in rows if key == column and row_scope == scope), None)
    if current is not None:
        print(f"EXISTS\t{table}\t{column}\t{current}")
        return
    append("column", [column, scope, label])
    print(f"ADDED\t{table}\t{column}\t{label}")


def run(arguments):
    if len(arguments) < 2:
        raise GlossaryError("usage: see the module docstring")
    kind, rest = arguments[0], arguments[1:]
    if kind == "table" and len(rest) == 2:
        add_table(*rest)
    elif kind == "column" and len(rest) == 3:
        add_column(*rest)
    else:
        raise GlossaryError("usage: see the module docstring")


if __name__ == "__main__":
    run_command(run)
