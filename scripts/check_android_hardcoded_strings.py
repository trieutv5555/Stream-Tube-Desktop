#!/usr/bin/env python3
"""Flag newly added hard-coded Android UI strings in Kotlin diffs.

This is an incremental guard, not a full Kotlin parser. It checks only added
lines in changed Kotlin files, leaving existing legacy literals untouched.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys

PATTERNS = [
    re.compile(r'\b(?:Text|BasicText|toast|showToast|setText)\s*\(\s*"([^"]*[A-Za-zÀ-ỹ][^"]*)"'),
    re.compile(r'\b(?:label|title|message|placeholder|contentDescription|headline|summary|supportingText)\s*=\s*"([^"]*[A-Za-zÀ-ỹ][^"]*)"'),
    re.compile(r'\b(?:Toast\.makeText)\s*\([^,]+,\s*"([^"]*[A-Za-zÀ-ỹ][^"]*)"'),
]
RESOURCE_LOOKUP = re.compile(r'\b(?:stringResource|\w+\.getString)\s*\(')
IGNORED = (
    "http://", "https://", "application/", "audio/", "video/",
    "yyyy", "MM-dd", "HH:mm", "%1$", "%2$",
)


def main() -> int:
    parser = argparse.ArgumentParser()
    baseline_file = __file__.replace("check_android_hardcoded_strings.py", "android_localization_baseline.txt")
    with open(baseline_file, encoding="utf-8") as handle:
        default_base = handle.read().strip()
    parser.add_argument("--base", default=default_base, help="Base commit/ref to compare against")
    args = parser.parse_args()

    try:
        diff = subprocess.run(
            ["git", "diff", "--unified=0", "--diff-filter=AM", f"{args.base}...HEAD", "--", "*.kt"],
            check=True, capture_output=True, text=True,
        ).stdout
    except subprocess.CalledProcessError as exc:
        print(exc.stderr, file=sys.stderr)
        return 2

    path = ""
    added: list[tuple[str, int, str]] = []
    line_no = 0
    for line in diff.splitlines():
        if line.startswith("+++ b/"):
            path = line[6:]
        elif line.startswith("@@"):
            match = re.search(r'\+(\d+)', line)
            line_no = int(match.group(1)) - 1 if match else 0
        elif line.startswith("+") and not line.startswith("+++"):
            line_no += 1
            added.append((path, line_no, line[1:]))
        elif not line.startswith("-"):
            line_no += 1

    findings = []
    for path, number, source in added:
        if "/src/test/" in path or RESOURCE_LOOKUP.search(source):
            continue
        for pattern in PATTERNS:
            for match in pattern.finditer(source):
                value = match.group(1).strip()
                if not value or value in IGNORED or not re.search(r'[A-Za-zÀ-ỹ]', value):
                    continue
                findings.append((path, number, value))
    if findings:
        print("New hard-coded UI strings found. Move these to Android string resources:")
        for path, number, value in findings:
            print(f"  {path}:{number}: {value}")
        return 1
    print("No obvious newly added hard-coded Android UI strings found.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
