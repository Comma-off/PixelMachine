import os
import subprocess
import tempfile
import unittest
from pathlib import Path

DESKTOP = (Path(__file__).resolve().parents[1] / "linuxfs/desktop/droiddeck-desktop").read_text()


class DesktopFileSearchTest(unittest.TestCase):
    def run_block(self, existing):
        start = DESKTOP.index("if [ -z \"$(kreadconfig6 --file baloofilerc")
        block = DESKTOP[start:DESKTOP.index("\nfi\n", start) + 4]
        with tempfile.TemporaryDirectory() as temp:
            for name, body in (("kreadconfig6", f"echo '{existing}'"), ("kwriteconfig6", 'printf "%s\\n" "$@"')):
                tool = Path(temp) / name
                tool.write_text("#!/bin/sh\n" + body + "\n")
                tool.chmod(0o755)
            env = dict(os.environ, HOME="/root", PATH=f"{temp}:{os.environ['PATH']}")
            return subprocess.run(["bash", "-c", block], env=env, check=True, capture_output=True, text=True).stdout.splitlines()

    def test_file_search_stays_out_of_the_phones_storage(self):
        self.assertEqual(["exclude folders", "/root/Storage/"], self.run_block("")[-2:])

    def test_a_list_of_the_users_own_is_kept(self):
        self.assertEqual([], self.run_block("/root/Private/"))


if __name__ == "__main__":
    unittest.main()
