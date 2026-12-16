#!/usr/bin/env python3
"""Renames the app in user-visible resource strings. Safe to run again after merging DroidDeck.

Names of things that still belong to upstream (DroidDeck-Proton, Droid-Deck/... repositories) and
the shared-storage folders the code still writes to (Download/DroidDeck) are left alone.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
NAME = re.compile(r"(?<![/A-Za-z])(?<!Proton )(?<!=.)DroidDeck(?!-(?:Proton|Bionic|Companion|Components|CI)|\sProton)")


def rebrand(text):
    return NAME.sub("PixelMachine", text)


def main():
    check = "--check" in sys.argv[1:]
    stale = []
    for path in sorted([*(ROOT / "app/src/main/res").glob("values*/*.xml"), *(ROOT / "shortcuts/src/main/res").glob("values*/*.xml")]):
        before = path.read_text(encoding="utf-8")
        after = rebrand(before)
        if after != before:
            stale.append(str(path.relative_to(ROOT)))
            if not check:
                path.write_text(after, encoding="utf-8")
    if check and stale:
        sys.exit("Run tools/pixelmachine/rebrand.py: " + ", ".join(stale))
    print(f"{len(stale)} file(s) {'to change' if check else 'changed'}")


if __name__ == "__main__":
    main()
