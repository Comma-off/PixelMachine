import subprocess
import tempfile
import unittest
from pathlib import Path

DESKTOP = (Path(__file__).resolve().parents[1] / "linuxfs/desktop/droiddeck-desktop").read_text()


class DesktopWallpaperTest(unittest.TestCase):
    def after(self, image):
        start = DESKTOP.index("dd_wallpaper=/usr")
        block = DESKTOP[start:DESKTOP.index("\nfi\n", start) + 4]
        with tempfile.TemporaryDirectory() as temp:
            folder = Path(temp) / "PixelMachine"
            (folder / "contents/images").mkdir(parents=True)
            (folder / "contents/images/1920x1080.svg").touch()
            rc = Path(temp) / "rc"
            rc.write_text("[Wallpaper]\nImage=%s\nFillMode=2\n" % image)
            block = block.replace("dd_wallpaper=/usr/share/wallpapers/PixelMachine", "dd_wallpaper=%s" % folder)
            subprocess.run(["bash", "-c", "dd_panel_rc=%s\n%s" % (rc, block)], check=True)
            return rc.read_text().splitlines()[1].replace(str(folder), "NEW")

    def test_droiddecks_wallpaper_is_replaced(self):
        for image in ("file:///usr/share/wallpapers/DroidDeck", "/usr/share/wallpapers/DroidDeck/contents/images/1920x1080.svg"):
            self.assertEqual("Image=file://NEW", self.after(image))

    def test_a_picture_the_user_chose_stays(self):
        for image in ("file:///root/Storage/Pictures/cat.jpg", "file:///usr/share/wallpapers/DroidDeckFan"):
            self.assertEqual("Image=" + image, self.after(image))


if __name__ == "__main__":
    unittest.main()
