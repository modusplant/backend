#!/usr/bin/env python3
"""Find the classes on the Watched API Surface of SKILL.md that Primary classes belong to or reach.

Usage:
  find_affected_classes.py <Primary class path from the repository root>...

Output lines are tab-separated and start with:
  PRIMARY   <path>            a Primary class on the surface
  DROPPED   <path>            a Primary class off the surface
  AFFECTED  <path>  <route>   a class on the surface that uses a Primary class, once per route; a route lists the class
                              names from the Primary class to the affected class, joined by " > "
  ERROR     <message>
"""
import re
import subprocess
import sys
from functools import lru_cache
from pathlib import Path

SKILL_DIR = Path(__file__).resolve().parents[1]
PROJECT_ROOT = SKILL_DIR.parents[2]
JAVA_PATHSPEC = "src/main/java/*.java"
BASE_PACKAGE_PATH = "src/main/java/kr/modusplant/"

CODE_SPAN = re.compile(r"`([^`]+)`")
TYPE_DECLARATION = re.compile(r"^(?:(?:public|abstract|final|sealed|non-sealed)\s+)*(?:class|record|enum)\s[^{]*", re.M)
TYPE_ARGUMENTS = re.compile(r"<[^<>]*>")


class LookupFailure(Exception):
    pass


def run_git(*arguments, accepted_codes=(0,)):
    result = subprocess.run(["git", *arguments], cwd=PROJECT_ROOT, capture_output=True, text=True, encoding="utf-8")
    if result.returncode not in accepted_codes:
        raise LookupFailure(f"git {arguments[0]}: {result.stderr.strip()}")
    return result


def class_name(path):
    return Path(path).stem


# --- 감시 대상 필터 ---

def section_lines(document, heading):
    match = re.search(rf"^### {re.escape(heading)}\n(.*?)(?=^#|\Z)", document, re.M | re.S)
    if match is None:
        raise LookupFailure(f"SKILL.md has no section '{heading}'")
    return match[1].splitlines()


def table_patterns(document, heading, column):
    rows = [line.strip("|").split("|") for line in section_lines(document, heading) if line.startswith("|")]
    header = [cell.strip() for cell in rows[0]] if rows else []
    if column not in header:
        raise LookupFailure(f"SKILL.md section '{heading}' has no column '{column}'")
    index = header.index(column)
    return [pattern for row in rows[2:] for pattern in CODE_SPAN.findall(row[index])]


def pattern_expression(pattern):
    expression = ""
    for token in re.findall(r"\*\*|\*|\{[^}]*\}|[^*{]+", pattern):
        if token == "**":
            expression += ".*"
        elif token == "*":
            expression += "[^/]*"
        elif token.startswith("{"):
            expression += "(?:" + "|".join(map(re.escape, token[1:-1].split(","))) + ")"
        else:
            expression += re.escape(token)
    return expression


def load_surface():
    document = (SKILL_DIR / "SKILL.md").read_text(encoding="utf-8")
    layers = table_patterns(document, "Layer → Notion Section", "Pattern")
    roots = table_patterns(document, "DB → Watched Roots", "Watched roots")
    cross_cutting = [match[1] for line in section_lines(document, "Cross-cutting")
                     if (match := re.match(r"- `([^`]+)`", line))]
    if not (layers and roots and cross_cutting):
        raise LookupFailure("SKILL.md lists no layer pattern, watched root, or cross-cutting file")
    layer = re.compile("(?:.*/)?(?:" + "|".join(map(pattern_expression, layers)) + ")")
    root = re.compile("|".join(map(pattern_expression, roots)))

    def is_on_surface(path):
        relative_path = path.removeprefix(BASE_PACKAGE_PATH)
        return relative_path in cross_cutting or bool(root.fullmatch(relative_path) and layer.fullmatch(relative_path))

    return is_on_surface


# --- 사용처 검색 ---

def is_followed(path):
    """엔티티는 여러 도메인이 함께 사용하여 무관한 컨트롤러까지 이어지므로 제외한다."""
    return "/adapter/mapper/" in path or ("/framework/outbound/" in path and "/jpa/entity/" not in path)


@lru_cache(maxsize=None)
def interface_candidate_names():
    paths = run_git("ls-files", "--cached", "--others", "--exclude-standard", "--", JAVA_PATHSPEC).stdout.splitlines()
    return {class_name(path) for path in paths if "/usecase/port/" in path or "/framework/outbound/" in path}


@lru_cache(maxsize=None)
def merge_base():
    upstream = run_git("rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{u}", accepted_codes=(0, 128))
    remote_branch = upstream.stdout.strip() if upstream.returncode == 0 else "origin/main"
    return run_git("merge-base", remote_branch, "HEAD").stdout.strip()


def read_source(path):
    file = PROJECT_ROOT / path
    if file.is_file():
        return file.read_text(encoding="utf-8")
    for revision in ("HEAD", merge_base()):
        result = run_git("show", f"{revision}:{path}", accepted_codes=(0, 128))
        if result.returncode == 0:
            return result.stdout
    raise LookupFailure(f"no such class: {path}")


def implemented_names(path):
    declaration = TYPE_DECLARATION.search(read_source(path))
    if declaration is None:
        return set()
    header, removed = declaration[0], 1
    while removed:
        header, removed = TYPE_ARGUMENTS.subn("", header)
    _, _, interfaces = header.partition(" implements ")
    return set(re.findall(r"\w+", interfaces)) & interface_candidate_names()


@lru_cache(maxsize=None)
def find_users(path):
    names = {class_name(path)} | (implemented_names(path) if is_followed(path) else set())
    patterns = [argument for name in sorted(names) for argument in ("-e", name)]
    result = run_git("grep", "--untracked", "-lwF", *patterns, "--", JAVA_PATHSPEC, accepted_codes=(0, 1))
    return [user for user in result.stdout.splitlines() if user != path]


def find_routes(primary):
    """Primary class에서 가까운 순서로 사용처를 찾아, 감시 대상 여부와 무관하게 (경로, 이동 경로)를 낸다."""
    predecessors = {primary: []}
    pending = [primary]
    while pending:
        source = pending.pop(0)
        for user in find_users(source):
            if user not in predecessors:
                predecessors[user] = []
                if is_followed(primary) and is_followed(user):
                    pending.append(user)
            predecessors[user].append(source)
    return predecessors


def list_routes(predecessors, path, primary, visited=()):
    if path == primary:
        return [[primary]]
    return [route + [path]
            for source in predecessors[path] if source not in visited
            for route in list_routes(predecessors, source, primary, (*visited, path))]


def main(primaries):
    if not primaries:
        raise LookupFailure("usage: see the module docstring")
    is_on_surface = load_surface()
    lines = []
    for primary in primaries:
        if not (primary.startswith("src/main/java/") and primary.endswith(".java")):
            raise LookupFailure(f"not a class path under src/main/java/: {primary}")
        read_source(primary)
        lines.append(f"{'PRIMARY' if is_on_surface(primary) else 'DROPPED'}\t{primary}")
    for primary in primaries:
        predecessors = find_routes(primary)
        for path in sorted(predecessors):
            if path != primary and is_on_surface(path):
                lines += [f"AFFECTED\t{path}\t{' > '.join(map(class_name, route))}"
                          for route in list_routes(predecessors, path, primary)]
    print("\n".join(lines))


if __name__ == "__main__":
    try:
        main(list(dict.fromkeys(sys.argv[1:])))
    except LookupFailure as failure:
        print(f"ERROR\t{failure}")
        sys.exit(1)
