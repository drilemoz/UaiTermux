import hashlib, subprocess, tempfile, unittest, sys, zipfile
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0,str(ROOT/'tools'))
from package_release import package

class ReleaseUpdateTests(unittest.TestCase):
    def test_package_and_metadata(self):
        with tempfile.TemporaryDirectory() as d:
            d=Path(d); apk=d/'fake.apk'; apk.write_bytes(b'fixture APK'); out=d/'out'
            z,a=package(ROOT/'manager',apk,21,out)
            fields=(out/'uai-update.tsv').read_text().strip().split('\t')
            self.assertEqual(fields[:4],['1','v0.1.0-alpha.21','21','1.0.156'])
            self.assertEqual(fields[4:], [hashlib.sha256(x.read_bytes()).hexdigest() for x in (z,a)])
            with zipfile.ZipFile(z) as f:
                self.assertIn('MANIFEST.json',f.namelist());self.assertIn('modules/updater_release.sh',f.namelist())
    def test_parser_and_version(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'meta'; h='a'*64
            p.write_text(f'1\tv0.1.0-alpha.10\t10\t1.0.145\t{h}\t{h}\n')
            script='source manager/modules/updater_release.sh; uai_release_parse "$1" && [[ "$UAI_RELEASE_BUILD" == 10 ]] && [[ $(TERMUX_VERSION=0.118.0+uai.9 uai_app_build) == 9 ]]'
            self.assertEqual(subprocess.run(['bash','-c',script,'test',str(p)],cwd=ROOT).returncode,0)
            p.write_text(f'1\t../bad\t10\t1.0.145\t{h}\t{h}\n')
            self.assertNotEqual(subprocess.run(['bash','-c',script,'test',str(p)],cwd=ROOT).returncode,0)
    def test_workflow_protects_publication(self):
        s=(ROOT/'.github/workflows/build-personal-apk.yml').read_text()
        for x in ['Signing mode: private', 'needs.build.outputs.release_ready', '--draft', '--draft=false --latest', 'sha256sum -c', 'persist-credentials: false']:
            self.assertIn(x,s)
