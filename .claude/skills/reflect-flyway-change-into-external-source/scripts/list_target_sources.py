#!/usr/bin/env python3
"""List the unpushed Flyway migrations, JPA entity classes, and enum classes, leaving out the enums of exceptions.

Usage:
  list_target_sources.py

Prints nothing when there is no such file. Otherwise, output lines are tab-separated and start with:
  BASE         <commit>               the commit that the unpushed changes start from
  UNCOMMITTED  <status>  <path>       a line of `git status --porcelain`
  COMMITTED    <status>  <path>...    a line of `git diff --name-status`; a rename has its old path, then its new path
On a failure, prints an ERROR line and exits with 1.
"""
import subprocess
import sys
from pathlib import Path

PROJECT_ROOT = Path(__file__).resolve().parents[4]
PATHSPECS = (
    "src/main/resources/db/migration/*.sql",
    "src/main/java/db/migration/*.java",
    "src/main/java/*/jpa/entity/*Entity.java",
    "src/main/java/*/enums/*.java",
    ":(exclude)src/main/java/*/exception/enums/*.java",
)


class GitFailure(Exception):
    pass


def run_git(*arguments, accepted_codes=(0,)):
    result = subprocess.run(["git", "-c", "core.quotePath=false", *arguments], cwd=PROJECT_ROOT, capture_output=True,
                            text=True, encoding="utf-8")
    if result.returncode not in accepted_codes:
        raise GitFailure(f"git {arguments[0]}: {result.stderr.strip()}")
    return result


def remote_branch():
    upstream = run_git("rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{u}", accepted_codes=(0, 128))
    return upstream.stdout.strip() if upstream.returncode == 0 else "origin/main"


def list_target_sources():
    base = run_git("merge-base", remote_branch(), "HEAD").stdout.strip()
    uncommitted = run_git("status", "--porcelain", "--", *PATHSPECS).stdout.splitlines()
    committed = run_git("diff", "--name-status", base, "HEAD", "--", *PATHSPECS).stdout.splitlines()
    if not (uncommitted or committed):
        return
    print(f"BASE\t{base}")
    for line in uncommitted:
        print(f"UNCOMMITTED\t{line[:2].strip()}\t{line[3:]}")
    for line in committed:
        print(f"COMMITTED\t{line}")


if __name__ == "__main__":
    try:
        list_target_sources()
    except GitFailure as failure:
        print(f"ERROR\t{failure}")
        sys.exit(1)
