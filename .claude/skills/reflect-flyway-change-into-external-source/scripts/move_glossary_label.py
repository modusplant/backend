#!/usr/bin/env python3
"""Move the Korean labels keyed by a renamed table in this skill's glossary/*.tsv files to its new name, never
overwriting an existing one.

Usage:
  move_glossary_label.py <old-table> <new-table>

Output lines are tab-separated and start with MOVED, EXISTS, NONE, or ERROR.
"""
import sys

# 스킬이 정해진 경로 밖에 쓰지 않도록, 공통 모듈의 바이트코드 캐시(__pycache__/)를 만들지 않는다.
sys.dont_write_bytecode = True

from glossary_label_store import GlossaryError, load, require_identifier, rewrite, run_command, table_label


def move_table_label(rows, old_table, new_table):
    old_row = next((row for row in rows if row[0] == old_table), None)
    if old_row is None:
        return False, False
    current = table_label(rows, new_table)
    if current is not None:
        print(f"EXISTS\t{new_table}\t{current}")
        return True, False
    old_row[0] = new_table
    print(f"MOVED\t{old_table}\t{new_table}\t{old_row[1]}")
    return True, True


def move_column_labels(rows, old_table, new_table):
    found = moved = False
    for row in rows:
        column, scope, label = row
        if scope != old_table:
            continue
        found = True
        current = next((row_label for key, row_scope, row_label in rows if key == column and row_scope == new_table),
                       None)
        if current is not None:
            print(f"EXISTS\t{new_table}\t{column}\t{current}")
            continue
        row[1] = new_table
        moved = True
        print(f"MOVED\t{old_table}\t{new_table}\t{column}\t{label}")
    return found, moved


def run(arguments):
    if len(arguments) != 2:
        raise GlossaryError("usage: see the module docstring")
    old_table, new_table = arguments
    require_identifier(old_table)
    require_identifier(new_table)
    # 한쪽 파일이 손상되어 있으면 어느 파일도 고치지 않도록, 두 파일을 모두 읽은 뒤에 쓴다.
    table_rows = load("table")
    column_rows = load("column")
    table_found, table_moved = move_table_label(table_rows, old_table, new_table)
    column_found, column_moved = move_column_labels(column_rows, old_table, new_table)
    if table_moved:
        rewrite("table", table_rows)
    if column_moved:
        rewrite("column", column_rows)
    if not (table_found or column_found):
        print(f"NONE\t{old_table}")


if __name__ == "__main__":
    run_command(run)
