#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
# Copyright Brekquater
#
# Prints a Markdown table of line, branch (condition) and method coverage per module, read from the JaCoCo XML reports
# that `./mvnw verify` writes. CI appends it to the job summary; the demo is left out because it is a sample.

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

REPORT = "target/site/jacoco/jacoco.xml"
COLUMNS = (("LINE", "Lines"), ("BRANCH", "Branches"), ("METHOD", "Methods"))


def counters(report: Path) -> dict:
    root = ET.parse(report).getroot()
    return {c.get("type"): (int(c.get("covered")), int(c.get("missed"))) for c in root.findall("counter")}


def percent(covered: int, missed: int) -> str:
    total = covered + missed
    return "n/a" if total == 0 else f"{100 * covered / total:.1f}%"


def cell(found: dict, kind: str) -> str:
    covered, missed = found.get(kind, (0, 0))
    return f"{percent(covered, missed)} ({covered}/{covered + missed})"


def main(root: Path) -> None:
    modules = sorted(p.parent.parent.parent.parent for p in root.glob(f"*/{REPORT}") if "demo" not in str(p))
    if not modules:
        sys.exit("No JaCoCo report found. Run ./mvnw verify first.")
    totals = {kind: [0, 0] for kind, _ in COLUMNS}
    print("### Coverage\n")
    print("| Module | " + " | ".join(label for _, label in COLUMNS) + " |")
    print("|---|" + "---|" * len(COLUMNS))
    for module in modules:
        found = counters(module / REPORT)
        for kind, _ in COLUMNS:
            covered, missed = found.get(kind, (0, 0))
            totals[kind][0] += covered
            totals[kind][1] += missed
        print(f"| `{module.name}` | " + " | ".join(cell(found, kind) for kind, _ in COLUMNS) + " |")
    print("| **All modules** | " + " | ".join(
        f"**{cell({kind: tuple(totals[kind])}, kind)}**" for kind, _ in COLUMNS) + " |")


if __name__ == "__main__":
    main(Path(sys.argv[1] if len(sys.argv) > 1 else "."))
