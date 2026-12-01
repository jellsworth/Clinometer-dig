#!/usr/bin/env python3
"""Fail if iOS or Android drift from shared/design-tokens.json.

Checks every color and tuning value in the tokens file against
ios/Clinometer/{Theme,InclinometerModel}.swift and the Android Theme.kt /
InclinometerModel.kt. Run locally or in CI:  python3 tools/check_parity.py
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

if errors:
    print("PARITY CHECK FAILED")
    for e in errors:
        print("  -", e)
    sys.exit(1)
print(f"Parity OK: {len(tokens['colors'])} colors, {len(tokens['tuning'])} tuning values match on iOS and Android.")
