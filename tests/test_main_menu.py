import subprocess, unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent
class MainMenuTests(unittest.TestCase):
    def test_compact_menu_routes(self):
        result = subprocess.run(['bash', str(ROOT/'manager/tools/test-main-menu-hubs.sh')], capture_output=True, text=True, timeout=10)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
