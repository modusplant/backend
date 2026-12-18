"""Shared storage, validation, and lookup of this skill's glossary/*.tsv files for the *_glossary_label.py scripts."""
import re
import sys
from pathlib import Path

EXIT_ERROR = 1

SKILL_DIR = Path(__file__).resolve().parents[1]
GLOSSARY_DIR = SKILL_DIR / "glossary"

HEADERS = {
    "table": ["table", "label"],
    "column": ["column", "table", "label"],
    "token": ["token", "scope", "korean"],
    "pattern": ["pattern", "korean"],
}
IDENTIFIER = re.compile(r"^[a-z0-9_]+$")


class GlossaryError(Exception):
    pass


def load(name):
    path = GLOSSARY_DIR / f"{name}.tsv"
    if not path.is_file():
        raise GlossaryError(f"missing file {path}")
    lines = path.read_text(encoding="utf-8").splitlines()
    if not lines or lines[0].split("\t") != HEADERS[name]:
        raise GlossaryError(f"{path.name}: header must be {'<TAB>'.join(HEADERS[name])}")
    rows = []
    for number, line in enumerate(lines[1:], start=2):
        fields = line.split("\t")
        if len(fields) != len(HEADERS[name]):
            raise GlossaryError(f"{path.name}:{number}: expected {len(HEADERS[name])} fields")
        rows.append(fields)
    return rows


def append(name, fields):
    path = GLOSSARY_DIR / f"{name}.tsv"
    content = path.read_text(encoding="utf-8")
    if content and not content.endswith("\n"):
        content += "\n"
    path.write_text(content + "\t".join(fields) + "\n", encoding="utf-8")


def rewrite(name, rows):
    path = GLOSSARY_DIR / f"{name}.tsv"
    # 줄바꿈만 바뀐 diff가 생기지 않도록, 파일의 기존 줄바꿈 문자를 유지한다.
    newline = "\r\n" if b"\r\n" in path.read_bytes() else "\n"
    lines = ["\t".join(HEADERS[name])] + ["\t".join(fields) for fields in rows]
    with path.open("w", encoding="utf-8", newline="") as file:
        file.write(newline.join(lines) + newline)


def require_identifier(value):
    if not IDENTIFIER.match(value):
        raise GlossaryError(f"invalid identifier '{value}'")


def require_label(value):
    if not value.strip() or "\t" in value or "\n" in value:
        raise GlossaryError("label must be non-empty and contain no tab or newline")


def table_label(rows, table):
    return next((label for key, label in rows if key == table), None)


def column_label(rows, table, column):
    specific = next((label for key, scope, label in rows if key == column and scope == table), None)
    if specific is not None:
        return specific
    return next((label for key, scope, label in rows if key == column and scope == ""), None)


def run_command(run):
    try:
        run(sys.argv[1:])
    except GlossaryError as error:
        print(f"ERROR\t{error}")
        sys.exit(EXIT_ERROR)
