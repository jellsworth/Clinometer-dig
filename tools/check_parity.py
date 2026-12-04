#!/usr/bin/env python3
"""Fail if iOS and Android drift apart.

1. Every color and tuning value in shared/design-tokens.json must match
   ios/Clinometer/{Theme,InclinometerModel}.swift and the Android Theme.kt /
   InclinometerModel.kt.
2. Every Swift and Kotlin source file must start with
   `// PARITY: twin of <repo-relative path>`, the twin must exist, and the
   twin's header must name this file back.

Run locally or in CI:  python3 tools/check_parity.py
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
KT = ROOT / "android/app/src/main/java/dev/trailtools/clinometer"
IOS = ROOT / "ios/Clinometer"

tokens = json.loads((ROOT / "shared/design-tokens.json").read_text())
swift = (IOS / "Theme.swift").read_text() + (IOS / "InclinometerModel.swift").read_text()
kotlin = (KT / "Theme.kt").read_text() + (KT / "InclinometerModel.kt").read_text()

errors = []

for name, hexval in tokens["colors"].items():
    want = hexval.upper()
    s = re.search(rf"\b{name}\s*=\s*Color\(hex:\s*0x([0-9A-Fa-f]{{6}})\)", swift)
    k = re.search(rf"\b{name}\s*=\s*Color\(0xFF([0-9A-Fa-f]{{6}})\)", kotlin)
    for platform, m in (("iOS", s), ("Android", k)):
        if not m:
            errors.append(f"{platform}: color '{name}' not found")
        elif m.group(1).upper() != want:
            errors.append(f"{platform}: color '{name}' is {m.group(1).upper()}, tokens say {want}")

num = r"(-?[0-9]+(?:\.[0-9]+)?)"
for name, value in tokens["tuning"].items():
    s = re.search(rf"\b{name}\b[^=\n]*=\s*{num}", swift)
    k = re.search(rf"\b{name}\b[^=\n]*=\s*{num}", kotlin)
    for platform, m in (("iOS", s), ("Android", k)):
        if not m:
            errors.append(f"{platform}: tuning '{name}' not found")
        elif abs(float(m.group(1)) - float(value)) > 1e-9:
            errors.append(f"{platform}: tuning '{name}' is {m.group(1)}, tokens say {value}")

# --- PARITY: headers -------------------------------------------------------

sources = sorted(
    list((ROOT / "ios").glob("Clinometer*/**/*.swift"))
    + list((ROOT / "android/app/src").glob("*/java/**/*.kt"))
)


def header(path: Path) -> str:
    """The leading block of // comment lines."""
    lines = []
    for line in path.read_text().splitlines():
        if not line.startswith("//"):
            break
        lines.append(line)
    return "\n".join(lines)


for src in sources:
    rel = src.relative_to(ROOT).as_posix()
    m = re.match(r"// PARITY: twin of (\S+)", header(src))
    if not m:
        errors.append(f"{rel}: first line must be '// PARITY: twin of <path>'")
        continue
    twin = ROOT / m.group(1)
    if not twin.is_file():
        errors.append(f"{rel}: twin '{m.group(1)}' does not exist")
    elif src.name not in header(twin):
        errors.append(f"{rel}: twin '{m.group(1)}' does not name {src.name} in its PARITY header")

if errors:
    print("PARITY CHECK FAILED")
    for e in errors:
        print("  -", e)
    sys.exit(1)
print(
    f"Parity OK: {len(tokens['colors'])} colors, {len(tokens['tuning'])} tuning values match "
    f"on iOS and Android; {len(sources)} source files have matching PARITY headers."
)
