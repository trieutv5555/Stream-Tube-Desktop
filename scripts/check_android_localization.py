#!/usr/bin/env python3
"""Validate Android app-language resource parity for Vietnamese."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "Android/StreamTube-Android/app/src/main/res"
DEFAULT = RES / "values"
VIETNAMESE = RES / "values-vi"
LOCALE_CONFIG = RES / "xml/locales_config.xml"
TRANSLATABLE_TAGS = {"string", "string-array", "plurals"}

def resources(path: Path):
    found = {}
    if not path.exists():
        return found
    for xml_file in sorted(path.glob("*.xml")):
        try:
            root = ET.parse(xml_file).getroot()
        except ET.ParseError as exc:
            raise SystemExit(f"Invalid XML: {xml_file}: {exc}")
        names = set()
        for child in root:
            if child.tag in TRANSLATABLE_TAGS:
                name = child.attrib.get("name")
                if name:
                    names.add(name)
        if names:
            found[xml_file.name] = names
    return found

base = resources(DEFAULT)
translated = resources(VIETNAMESE)
errors = []
for filename, names in base.items():
    vi_names = translated.get(filename, set())
    missing = sorted(names - vi_names)
    if missing:
        errors.append(f"{filename}: missing Vietnamese resources: {', '.join(missing)}")
for filename in sorted(set(translated) - set(base)):
    errors.append(f"{filename}: Vietnamese file has no matching default resource file")

try:
    locale_root = ET.parse(LOCALE_CONFIG).getroot()
    locales = {
        element.attrib.get("{http://schemas.android.com/apk/res/android}name")
        for element in locale_root.findall("locale")
    }
except (ET.ParseError, FileNotFoundError) as exc:
    errors.append(f"Cannot read locale config: {exc}")
    locales = set()

if "vi" not in locales:
    errors.append("res/xml/locales_config.xml must declare the Vietnamese locale (vi)")

if errors:
    print("Android localization validation failed:")
    for error in errors:
        print(f" - {error}")
    sys.exit(1)

total = sum(len(names) for names in base.values())
print(f"Android localization OK: {total} Vietnamese resource entries; locale vi is declared.")
