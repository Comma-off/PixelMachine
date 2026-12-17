import hashlib
import json
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TOOLS = ROOT / "tools/pixelmachine"
GRADLE = (ROOT / "app/build.gradle").read_text()
VERSION = re.search(r'versionName "(.*)"', GRADLE).group(1)


class PixelMachineReleaseTest(unittest.TestCase):
    def catalog(self, version):
        with tempfile.TemporaryDirectory() as temp:
            apk = Path(temp) / f"PixelMachine-{version}.apk"
            apk.write_bytes(b"apk")
            return subprocess.run(
                [sys.executable, TOOLS / "catalog.py", apk, "--tag", "v" + version, "--version", version, "--code", "15",
                 "--signer", "a" * 64, "--repo", "Comma-off/PixelMachine", "--commit", "b" * 40,
                 "--news", TOOLS / "whats-new.txt"], capture_output=True, text=True)

    def test_the_news_are_about_the_version_being_built(self):
        self.assertEqual(VERSION, (TOOLS / "whats-new.txt").read_text().splitlines()[0])

    def test_the_catalog_names_the_release_and_its_apk(self):
        result = self.catalog(VERSION)
        self.assertEqual("", result.stderr)
        stable = json.loads(result.stdout)["stable"]
        self.assertEqual("v" + VERSION, stable["tag"])
        self.assertTrue(stable["summary"])
        self.assertNotIn("\n", stable["summary"])
        apk = stable["apks"]["com.pixel.machine"]
        self.assertEqual(f"https://github.com/Comma-off/PixelMachine/releases/download/v{VERSION}/PixelMachine-{VERSION}.apk", apk["url"])
        self.assertEqual(hashlib.sha256(b"apk").hexdigest(), apk["sha256"])

    def test_the_named_signing_keys_are_fingerprints(self):
        for name in ("release-signer.sha256", "next-signer.sha256"):
            path = ROOT / "keystore" / name
            if path.exists():
                self.assertRegex(path.read_text(), r"\A[0-9a-f]{64}\n\Z")

    def test_old_news_stop_a_release(self):
        self.assertNotEqual(0, self.catalog("99.0.0").returncode)


if __name__ == "__main__":
    unittest.main()
