"""Validate canonical manager source integrity."""
import hashlib,json,unittest,sys
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
sys.path.insert(0,str(ROOT/'tools'))
from integrate import validate_manager
class ManagerSourceTests(unittest.TestCase):
    def test_manifest(self):
        folder=ROOT/'manager'
        m=validate_manager(folder)
        self.assertEqual(m['version'],'1.0.164')
        self.assertEqual(len(m['files']),162)
    def test_all_source_files_declared(self):
        folder=ROOT/'manager'
        m=json.loads((folder/'MANIFEST.json').read_text())
        files={p.relative_to(folder).as_posix() for p in folder.rglob('*') if p.is_file() and '__pycache__' not in p.parts and p.suffix!='.pyc'}
        self.assertEqual(files,set(m['files'])|{'MANIFEST.json'})
