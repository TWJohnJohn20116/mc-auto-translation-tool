#!/usr/bin/env python3
"""Locate the newest non-expired ``prepared-release-<version>`` Actions artifact.

``prepare-release.yml`` uploads the raw target JARs, SHA256SUMS.txt and the installable
manifest as one artifact.  The artifact name is stable across runs (the version is part of
it); GitHub keeps every run's artifact separately, so the consumer has to ask for the newest
non-expired one and use its ``workflow_run.id`` with ``gh run download``.  Selection is a pure
function so it can be unit-tested without network access.
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
from urllib.parse import quote


def select_run_id(pages: list, name: str, allowed_branches: set[str] | None = None) -> int:
    """Return the workflow run id owning the newest non-expired artifact called ``name``.

    ``allowed_branches`` limits candidates to the branch the prepare-release run executed on.
    Release publishing passes ``{"main"}`` so an artifact produced by an unmerged feature
    branch can never be uploaded by a manual rebuild; a branch dry run also allows its own
    branch name.  ``None`` keeps the pure newest-wins behaviour for callers that only need
    the artifact shape (build.yml still compares the manifest with the committed one).
    """
    best = None
    for page in pages:
        if not isinstance(page, dict):
            continue
        for artifact in page.get("artifacts") or []:
            if not isinstance(artifact, dict) or artifact.get("name") != name:
                continue
            if artifact.get("expired"):
                continue
            run = artifact.get("workflow_run") or {}
            run_id = run.get("id")
            if not isinstance(run_id, int):
                continue
            if allowed_branches is not None and run.get("head_branch") not in allowed_branches:
                continue
            key = (str(artifact.get("created_at") or ""), int(artifact.get("id") or 0))
            if best is None or key > best[0]:
                best = (key, run_id)
    if best is None:
        raise LookupError(
            f"找不到未過期的 Actions artifact：{name}；請先執行 prepare-release.yml（artifact 保留 30 天）"
        )
    return best[1]


def fetch_pages(repo: str, name: str) -> list:
    cmd = [
        "gh", "api", "--paginate", "--slurp",
        f"repos/{repo}/actions/artifacts?name={quote(name, safe='')}&per_page=100",
    ]
    proc = subprocess.run(cmd, capture_output=True, text=True)
    if proc.returncode != 0:
        raise RuntimeError(proc.stderr.strip() or f"gh api exited with {proc.returncode}")
    return json.loads(proc.stdout)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", required=True, help="owner/name of the GitHub repository")
    parser.add_argument("--name", required=True, help="exact Actions artifact name")
    parser.add_argument(
        "--branch",
        action="append",
        dest="branches",
        help="only accept artifacts whose prepare-release run executed on this branch; repeatable",
    )
    args = parser.parse_args(argv)
    allowed = set(args.branches) if args.branches else None
    try:
        print(select_run_id(fetch_pages(args.repo, args.name), args.name, allowed))
    except (LookupError, RuntimeError, json.JSONDecodeError) as error:
        print(f"::error::{error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
