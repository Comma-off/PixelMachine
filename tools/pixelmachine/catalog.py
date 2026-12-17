#!/usr/bin/env python3
"""Writes the update catalog AppUpdates.kt reads from the newest GitHub release."""
import argparse
import hashlib
import json
import time
from pathlib import Path

PACKAGE = "com.pixel.machine"


def summary(news, version):
    """The text under the version on the first line, as one paragraph."""
    lines = news.read_text(encoding="utf-8").splitlines()
    if lines[0] != version:
        raise SystemExit(f"{news} is about {lines[0]}, not {version}")
    return " ".join(line.removeprefix("- ").strip() for line in lines[1:] if line.strip())


def catalog(apk, tag, version, code, signer, repo, commit, news, now):
    base = f"https://github.com/{repo}/releases"
    return {
        "schema": 1, "sourceRepo": repo, "ciRepo": repo,
        "stable": {
            "tag": tag, "title": f"PixelMachine {version}", "summary": summary(news, version), "commit": commit, "pr": 0,
            "version": version, "versionCode": code, "publishedAt": now, "url": f"{base}/tag/{tag}",
            "apks": {PACKAGE: {
                "name": apk.name, "url": f"{base}/download/{tag}/{apk.name}", "size": apk.stat().st_size,
                "sha256": hashlib.sha256(apk.read_bytes()).hexdigest(), "packageName": PACKAGE,
                "versionCode": code, "signerSha256": signer,
            }},
        },
        "preview": None, "tests": [],
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    for name in ("tag", "version", "signer", "repo", "commit"):
        parser.add_argument("--" + name, required=True)
    parser.add_argument("--code", type=int, required=True)
    parser.add_argument("--news", type=Path, required=True)
    args = vars(parser.parse_args())
    print(json.dumps(catalog(now=int(time.time() * 1000), **args), indent=2))


if __name__ == "__main__":
    main()
