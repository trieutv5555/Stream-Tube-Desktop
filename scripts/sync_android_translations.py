#!/usr/bin/env python3
"""Sync upstream Android string resources into one strings.xml per locale.

This script only synchronizes Android string resources. It never merges application
code, changes branches, creates commits, or runs a build.
"""
from __future__ import annotations

import argparse
import copy
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

UPSTREAM_URL = "https://github.com/Avaneesh-Inamdar/Stream-Tube-Desktop.git"
ANDROID_RES = Path("Android/StreamTube-Android/app/src/main/res")
SUPPORTED_LOCALES = ("values", "values-vi", "values-ru")
RESOURCE_TAGS = {"string", "plurals", "string-array"}


def git(*args: str, check: bool = True) -> str:
    result = subprocess.run(
        ["git", *args], text=True, stdout=subprocess.PIPE,
        stderr=subprocess.PIPE, check=False
    )
    if check and result.returncode:
        raise RuntimeError(result.stderr.strip() or f"git {' '.join(args)} failed")
    return result.stdout


def parse_xml(data: str, source: str) -> ET.Element:
    try:
        parser = ET.XMLParser(target=ET.TreeBuilder(insert_comments=True))
        root = ET.fromstring(data, parser=parser)
    except ET.ParseError as exc:
        raise RuntimeError(f"Invalid XML in {source}: {exc}") from exc
    if root.tag != "resources":
        raise RuntimeError(f"Unexpected root element in {source}: {root.tag}")
    return root


def key_of(element: ET.Element):
    name = element.get("name")
    if not name or element.tag not in RESOURCE_TAGS:
        return None
    if element.get("translatable") == "false":
        return None
    return element.tag, name


def upstream_resources(ref: str, folder: str) -> dict:
    prefix = f"{ANDROID_RES.as_posix()}/{folder}/"
    paths = git("ls-tree", "-r", "--name-only", ref, "--", prefix).splitlines()
    merged = {}
    for path in paths:
        if not path.endswith(".xml") or "/" in path[len(prefix):]:
            continue
        content = git("show", f"{ref}:{path}")
        root = parse_xml(content, path)
        for child in root:
            key = key_of(child)
            if key:
                merged[key] = copy.deepcopy(child)
    return merged


def local_root(path: Path) -> ET.Element:
    if path.exists():
        return parse_xml(path.read_text(encoding="utf-8"), str(path))
    return ET.Element("resources")


def write_root(path: Path, root: ET.Element) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    ET.indent(root, space="    ")
    body = ET.tostring(root, encoding="unicode", short_empty_elements=True)
    path.write_text('<?xml version="1.0" encoding="utf-8"?>\n' + body + "\n", encoding="utf-8")


def merge(root: ET.Element, incoming: dict, replace_existing: bool) -> tuple[int, int]:
    positions = {}
    for index, child in enumerate(list(root)):
        key = key_of(child)
        if key:
            positions[key] = index
    added = replaced = 0
    for key, element in incoming.items():
        if key in positions:
            if replace_existing:
                root[positions[key]] = copy.deepcopy(element)
                replaced += 1
        else:
            root.append(copy.deepcopy(element))
            positions[key] = len(root) - 1
            added += 1
    return added, replaced


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Fetch upstream and consolidate Android translations into one XML per locale."
    )
    parser.add_argument("--upstream-ref", help="Use an existing local Git ref; skips fetching.")
    parser.add_argument("--dry-run", action="store_true", help="Report changes without writing files.")
    args = parser.parse_args()

    if not (Path(".git").exists() or git("rev-parse", "--is-inside-work-tree", check=False).strip() == "true"):
        raise RuntimeError("Run this script from inside the repository.")

    if args.upstream_ref:
        ref = args.upstream_ref
    else:
        print("Fetching upstream main (no local branch is changed)...")
        git("fetch", "--no-tags", UPSTREAM_URL, "main")
        ref = git("rev-parse", "FETCH_HEAD").strip()

    upstream_default = upstream_resources(ref, "values")
    if not upstream_default:
        raise RuntimeError("No translatable string resources found in upstream values/.")

    results = []
    missing_vi = []
    for folder in SUPPORTED_LOCALES:
        target = ANDROID_RES / folder / "strings.xml"
        root = local_root(target)

        if folder == "values":
            added, replaced = merge(root, upstream_default, replace_existing=True)
        elif folder == "values-vi":
            # Keep every existing Vietnamese translation. New keys receive the
            # English source text as a visible fallback and are listed for review.
            added, replaced = merge(root, upstream_default, replace_existing=False)
            existing = {key_of(child) for child in root}
            missing_vi = sorted(
                f"{tag}/{name}" for tag, name in upstream_default
                if (tag, name) in existing and
                not any(key_of(child) == (tag, name) for child in root)
            )
            # Existing Vietnamese keys that were just copied from English are
            # exactly the keys added during this run.
            added_keys = set()
            current_keys = {key_of(child) for child in root}
            old_root = local_root(target)
            old_keys = {key_of(child) for child in old_root}
            added_keys = current_keys - old_keys
            missing_vi = sorted(f"{tag}/{name}" for tag, name in added_keys)
        else:
            upstream_locale = upstream_resources(ref, folder)
            added, replaced = merge(root, upstream_locale, replace_existing=False)

        results.append((folder, added, replaced, target))
        if not args.dry_run:
            write_root(target, root)

    print(f"Upstream ref: {ref}")
    for folder, added, replaced, target in results:
        action = "would update" if args.dry_run else "updated"
        print(f"{action} {target}: {added} added, {replaced} refreshed")
    if missing_vi:
        print("\nVietnamese keys needing translation (currently show English fallback):")
        for key in missing_vi:
            print(f"  - {key}")
    else:
        print("\nNo new Vietnamese fallback keys.")
    print("\nNo application code, Git branch, CI workflow, or release was changed.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (RuntimeError, OSError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        raise SystemExit(1)
