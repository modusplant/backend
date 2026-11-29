#!/usr/bin/env python3
"""Look up Korean labels in this skill's glossary/*.tsv files.

Usage:
  lookup_glossary_label.py table <table>...
  lookup_glossary_label.py column <table> <column>...

Output lines are tab-separated and start with FOUND, MISSING, or ERROR.
"""
import sys

# 스킬이 정해진 경로 밖에 쓰지 않도록, 공통 모듈의 바이트코드 캐시(__pycache__/)를 만들지 않는다.
sys.dont_write_bytecode = True

from glossary_label_store import GlossaryError, column_label, load, run_command, table_label


def lookup_table(tables):
    rows = load("table")
    for table in tables:
        label = table_label(rows, table)
        print(f"FOUND\t{table}\t{label}" if label is not None else f"MISSING\t{table}")


def lookup_column(table, columns):
    rows = load("column")
    for column in columns:
        label = column_label(rows, table, column)
        print(f"FOUND\t{table}\t{column}\t{label}" if label is not None else f"MISSING\t{table}\t{column}")


def run(arguments):
    if len(arguments) < 2:
        raise GlossaryError("usage: see the module docstring")
    kind, rest = arguments[0], arguments[1:]
    if kind == "table":
        lookup_table(rest)
    elif kind == "column" and len(rest) >= 2:
        lookup_column(rest[0], rest[1:])
    else:
        raise GlossaryError("usage: see the module docstring")


if __name__ == "__main__":
    run_command(run)
