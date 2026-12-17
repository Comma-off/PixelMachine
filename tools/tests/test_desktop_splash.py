import json
import re
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DESKTOP = ROOT / "tools/linuxfs/desktop"
PAGE = (DESKTOP / "splash/Splash.qml").read_text()
WALLPAPER = (ROOT / "tools/pixelmachine/wallpaper.py").read_text()
LETTER = re.search(r"LETTER = \((.*?)\)", WALLPAPER, re.S)
ROWS = re.findall(r'"([#o.]+)"', LETTER.group(1))


class DesktopSplashTest(unittest.TestCase):
    def config(self, installed):
        script = (DESKTOP / "droiddeck-desktop").read_text()
        start = script.index("dd_splash=")
        block = script[start:script.index("\nfi\n", start) + 4]
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            rc = root / "etc/xdg/ksplashrc"
            rc.parent.mkdir(parents=True)
            rc.write_text("[KSplash]\nEngine=none\nTheme=None\n")
            theme = root / "usr/share/plasma/look-and-feel/org.pixelmachine.splash/contents/splash"
            if installed:
                theme.mkdir(parents=True)
                (theme / "Splash.qml").touch()
            block = block.replace("/usr/share/plasma", f"{root}/usr/share/plasma").replace("/etc/xdg", f"{root}/etc/xdg")
            subprocess.run(["bash", "-euc", block], check=True)
            return rc.read_text()

    def test_the_image_default_becomes_our_splash(self):
        self.assertEqual("[KSplash]\nEngine=KSplashQML\nTheme=org.pixelmachine.splash\n", self.config(True))

    def test_plasma_starts_without_a_splash_when_ours_is_missing(self):
        self.assertIn("Engine=none", self.config(False))

    def test_the_theme_has_the_id_of_its_folder(self):
        package = json.loads((DESKTOP / "splash/metadata.json").read_text())
        self.assertEqual("org.pixelmachine.splash", package["KPlugin"]["Id"])
        self.assertEqual("Plasma/LookAndFeel", package["KPackageStructure"])

    def test_the_splash_writes_the_wallpapers_letter(self):
        strokes = json.loads(re.search(r"strokes: (\[\[.*\]\])", PAGE).group(1))
        tiles = [[x, y] for y, row in enumerate(ROWS) for x, cell in enumerate(row) if cell == "#"]
        self.assertEqual(sorted(tiles), sorted(strokes))

    def test_the_terminal_logo_is_the_same_letter(self):
        lines = (DESKTOP / "fastfetch-logo.txt").read_text().splitlines()
        drawn = []
        for line in lines[::2]:
            cells, color = "", "."
            for token in re.findall(r"\$\d|.{1,4}", line):
                if token[0] == "$":
                    color = {"1": "#", "2": "o"}[token[1]]
                else:
                    cells += color if token.strip() else "."
            drawn.append(cells.ljust(5, "."))
        self.assertEqual(ROWS, drawn)


if __name__ == "__main__":
    unittest.main()
