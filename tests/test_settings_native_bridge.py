import hashlib, os, subprocess, tempfile, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]

class SettingsBridgeTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.addCleanup(self.tmp.cleanup)
        self.home=Path(self.tmp.name); self.panel=self.home/'Painel'; self.panel.mkdir()
        self.conf=self.panel/'.manager.conf'
    def run_bridge(self,action,data='',extra=()):
        return subprocess.run(['bash',str(ROOT/'manager/manager.sh'),'--settings-nativo',action,*extra],input=data,text=True,capture_output=True,env=dict(os.environ,HOME=str(self.home)),timeout=10)
    def snapshot(self):
        r=self.run_bridge('read'); self.assertEqual(r.returncode,0,r.stderr)
        rows=dict(line.split('\t',1) for line in r.stdout.splitlines()); rev=rows.pop('UAI-SETTINGS1'); self.assertEqual(len(rows),19)
        return rev,rows
    def test_defaults_and_existing_classic_config_roundtrip(self):
        rev,rows=self.snapshot(); self.assertEqual(rev,'absent');self.assertFalse(self.conf.exists()); self.assertEqual(rows['AUTO_UPDATE_ENABLED'],'true')
        self.conf.write_text('# comment\nCUSTOM="keep me"\nCORES_ATIVADAS=false\nLOG_MAX_MB=8\nLOG_MAX_MB=9\n')
        rev,rows=self.snapshot(); self.assertEqual(rows['LOG_MAX_MB'],'9'); self.assertEqual(rows['CORES_ATIVADAS'],'false')
        r=self.run_bridge('write',rev+'\nLOG_MAX_MB\t20\nDESTINO_IMPORTACAO_PADRAO\tprojetos\nEXCLUSOES_PADRAO\tnode_modules *.tmp\n');self.assertEqual(r.returncode,0,r.stderr)
        self.assertEqual(r.stdout,'UAI-SETTINGS-SAVED\n');self.assertEqual(self.conf.stat().st_mode & 0o777,0o600)
        self.assertIn('# comment\nCUSTOM="keep me"\nCORES_ATIVADAS=false\n',self.conf.read_text());self.assertEqual(self.conf.read_text().count('LOG_MAX_MB='),1)
        r=subprocess.run(['bash','-euc','source manager/modules/core.sh; source manager/modules/config.sh; carregar_config; printf "%s|%s|%s" "$LOG_MAX_MB" "$DESTINO_IMPORTACAO_PADRAO" "$EXCLUSOES_PADRAO"'],cwd=ROOT,env=dict(os.environ,HOME=str(self.home)),capture_output=True,text=True)
        self.assertEqual(r.returncode,0,r.stderr); self.assertEqual(r.stdout,'20|projetos|node_modules *.tmp')
    def test_invalid_stale_and_no_partial_write(self):
        self.conf.write_text('LOG_MAX_MB=5\n'); rev,_=self.snapshot(); original=self.conf.read_bytes()
        for payload in ['LOG_MAX_MB\t0','LOG_MAX_MB\t08','LOG_MAX_MB\t101','TEMPO_DETECTAR_PORTA\t121','AUTO_UPDATE_ENABLED\tyes','CONFLITO_PADRAO\tbad','GITHUB_BRANCH_PADRAO\t../main','EXCLUSOES_PADRAO\tbad"quote','UNKNOWN\tx','LOG_MAX_MB\t6\nLOG_MAX_MB\t7','LOG_MAX_MB\t6\nUNKNOWN\tx']:
            r=self.run_bridge('write',rev+'\n'+payload+'\n');self.assertNotEqual(r.returncode,0,payload);self.assertEqual(self.conf.read_bytes(),original)
        self.conf.write_text('LOG_MAX_MB=7\n');r=self.run_bridge('write',rev+'\nLOG_MAX_MB\t9\n');self.assertEqual(r.returncode,4);self.assertEqual(self.conf.read_text(),'LOG_MAX_MB=7\n')
        self.assertFalse((self.panel/'.manager.lock').exists())
    def test_no_execution_or_credential_access(self):
        marker=self.home/'executed'; self.conf.write_text('UNKNOWN=$(touch '+str(marker)+')\n')
        rev,rows=self.snapshot(); self.assertNotIn('UNKNOWN',rows); self.assertFalse(marker.exists())
        r=self.run_bridge('write',rev+'\nEXCLUSOES_PADRAO\t$(touch '+str(marker)+')\n');self.assertEqual(r.returncode,0,r.stderr);self.assertFalse(marker.exists())
        ssh=self.home/'.ssh';ssh.mkdir();key=ssh/'private';key.write_text('private fixture');before=key.read_bytes();self.snapshot();self.assertEqual(key.read_bytes(),before)
    def test_lock_links_and_legacy_invalid(self):
        lock=self.panel/'.manager.lock';lock.mkdir();self.assertNotEqual(self.run_bridge('read').returncode,0);self.assertTrue(lock.exists());lock.rmdir()
        target=self.home/'target';target.write_text('LOG_MAX_MB=5\n');self.conf.symlink_to(target);self.assertNotEqual(self.run_bridge('read').returncode,0);self.assertNotEqual(self.run_bridge('write','absent\nLOG_MAX_MB\t6\n').returncode,0);self.assertEqual(target.read_text(),'LOG_MAX_MB=5\n');self.conf.unlink()
        os.link(target,self.conf);self.assertNotEqual(self.run_bridge('read').returncode,0);self.conf.unlink()
        self.conf.write_text('LOG_MAX_MB=999\n');self.assertNotEqual(self.run_bridge('read').returncode,0);self.assertEqual(self.conf.read_text(),'LOG_MAX_MB=999\n')
        self.assertNotEqual(self.run_bridge('read',extra=('bad',)).returncode,0)
    def test_native_wiring(self):
        s=(ROOT/'integration/UaiSettingsNative.java').read_text(); p=(ROOT/'integration/UaiManagerPanel.java').read_text()
        for marker in ['Switch','Spinner','EditText','BUSY.compareAndSet','--settings-nativo','UAI-SETTINGS-SAVED','setCancelable(false)','Revisar proteção de arquivos','getOutputStream()']:
            self.assertIn(marker,s)
        for marker in ['UaiSettingsNative.edit','UaiSettingsNative.paths','UaiSettingsNative.appearance','showSsh(a,client,back)','"1.0.161"','home_icons','home_descriptions']:
            self.assertIn(marker,p)
    def test_java_snapshot_and_field_validation(self):
        import shutil
        if not shutil.which('javac') or not shutil.which('java'): self.skipTest('JDK unavailable')
        source=(ROOT/'integration/UaiSettingsNative.java').read_text()
        fragment=source.split('    private static boolean valid(',1)[1].split('    private static final class Result',1)[0]
        java='import java.util.*; import java.nio.file.*; public class SettingsFixture {\n private static boolean valid('+fragment+'''
        public static void main(String[] args) throws Exception {
            String data=new String(Files.readAllBytes(Paths.get(args[0])),java.nio.charset.StandardCharsets.UTF_8);
            Snapshot s=Snapshot.parse(data);
            if (!s.revision.equals("absent") || s.values.size()!=19 || !s.values.get("LOG_MAX_MB").equals("5")) throw new AssertionError();
            String[] field={"LOG_MAX_MB","Logs","number","1","100"};
            if(!valid(field,"100") || valid(field,"101") || valid(field,"08") || valid(field,"1\\n2")) throw new AssertionError();
            String[] branch={"GITHUB_BRANCH_PADRAO","Branch","text"};
            if(!valid(branch,"feature/test") || valid(branch,"../main") || valid(branch,"-main")) throw new AssertionError();
            try {Snapshot.parse(data.replace("UAI-SETTINGS1","INVALID"));throw new AssertionError();} catch(IllegalArgumentException expected) {}
        }}'''
        p=self.home/'SettingsFixture.java';p.write_text(java);snap=self.home/'snapshot';snap.write_text(self.run_bridge('read').stdout)
        for cmd in [['javac','--release','8',str(p)],['java','-cp',str(self.home),'SettingsFixture',str(snap)]]:
            r=subprocess.run(cmd,capture_output=True,text=True,timeout=15);self.assertEqual(r.returncode,0,r.stderr)
