import subprocess, tempfile, unittest, shutil
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent

class NativeUpdateTests(unittest.TestCase):
    def shell(self, code):
        r = subprocess.run(['bash','-euo','pipefail','-c',code],cwd=ROOT,capture_output=True,text=True,timeout=10)
        self.assertEqual(r.returncode,0,r.stdout+r.stderr)
        return r.stdout

    def test_direct_routes(self):
        self.assertEqual(self.shell('''source manager/modules/app.sh
uai_release_direct() { echo "$1"; }
atualizar_manager_avancado() { echo extras; }
for route in atualizarapp atualizarmanager atualizacoesextras; do
 painel_rota_valida "$route"; painel_abrir_rota "$route"
done
''').splitlines(),['app','manager','extras'])

    def test_requery_and_fail_closed(self):
        self.assertEqual(self.shell('''source manager/modules/updater_release.sh
uai_release_query() { echo query; return 1; }
warn() { :; }; info() { :; }; pause() { :; }
uai_release_apk_install() { exit 9; }; uai_release_manager_install() { exit 9; }
uai_release_direct app
uai_release_query() { echo query; }
uai_release_manager_install() { echo manager; }
uai_release_direct manager
if uai_release_direct bad; then exit 3; fi
''').splitlines(),['','Consultando versões publicadas...','query','','Consultando versões publicadas...','query','manager'])

    def test_metadata_java(self):
        self.assertIsNotNone(shutil.which('javac'))
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp)/'Check.java'
            p.write_text('''package com.termux.app;
import java.net.URL;
import java.io.IOException;
public class Check {
  public static void main(String[] args) throws Exception {
    String h = new String(new char[64]).replace('\\0','a');
    String valid = "1\\tv0.1.0-alpha.16\\t16\\t1.0.151\\t"+h+"\\t"+h+"\\n";
    UaiUpdateMetadata r=UaiUpdateMetadata.parse(valid);
    if(r.build!=16 || !r.manager.equals("1.0.151")) throw new AssertionError();
    if(UaiUpdateMetadata.compare("1.0.151","1.0.99")<=0 || UaiUpdateMetadata.compare("1.0.151","1.0.151")!=0 || UaiUpdateMetadata.compare("1.0.99","1.0.151")>=0) throw new AssertionError();
    if(UaiUpdateMetadata.appBuild("0.118.0+uai.16")!=16 || UaiUpdateMetadata.appBuild("unknown")!=-1) throw new AssertionError();
    for(String bad:new String[]{valid.replace("alpha.16","alpha.17"),valid+"extra",valid.replace(h,"bad"),valid.replace("1.0.151","1.0.151;bad")}) {
        try { UaiUpdateMetadata.parse(bad); throw new AssertionError(); } catch(IOException expected) {}
    }
    if(!UaiUpdateMetadata.allowed(new URL("https://release-assets.githubusercontent.com/a")) || UaiUpdateMetadata.allowed(new URL("http://github.com/a")) || UaiUpdateMetadata.allowed(new URL("https://github.com.evil.test/a"))) throw new AssertionError();
  }
}''')
            subprocess.run(['javac','--release','8','-d',tmp,str(ROOT/'integration/UaiUpdateMetadata.java'),str(p)],check=True)
            subprocess.run(['java','-cp',tmp,'com.termux.app.Check'],check=True)

    def test_graphical_lookup_guard(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        for part in ['new Thread(', 'runOnUiThread(', '!dialog.isShowing()', 'apk.setEnabled(appNew)', 'manager.setEnabled(managerNew)', 'direct ? "atualizarapp" : "atualizacoes"', 'direct ? "atualizarmanager" : "atualizacoes"']:
            self.assertIn(part,s)
