import os, subprocess, tempfile, unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent

class NativeProjectsTests(unittest.TestCase):
    def fixture(self, home):
        panel=home/'Painel'; projects=panel/'projetos'; projects.mkdir(parents=True)
        for name in ['Meu Site', 'Projeto $(echo NAO)', 'a|b']:
            p=projects/name; p.mkdir(); (p/'index.php').touch()
        (projects/'Sem projeto').mkdir()
        (home/'externo').mkdir(); (home/'externo/index.php').touch()
        (projects/'externo').symlink_to(home/'externo', target_is_directory=True)
        return projects
    def test_readonly_list(self):
        with tempfile.TemporaryDirectory() as tmp:
            home=Path(tmp); projects=self.fixture(home)
            before=set(home.rglob('*'))
            r=subprocess.run(['bash','manager/manager.sh','--listar-projetos-nativo'],cwd=ROOT,env=dict(os.environ,HOME=tmp),capture_output=True,timeout=10)
            self.assertEqual(r.returncode,0,r.stderr)
            self.assertEqual(set(home.rglob('*')),before)
            data=r.stdout.decode().split('\0')
            self.assertEqual(dict(zip(data[::2],data[1::2])),{str(projects/'Meu Site'):'Meu Site',str(projects/'Projeto $(echo NAO)'):'Projeto $(echo NAO)'})
    def test_list_allows_readonly_while_active_manager(self):
        with tempfile.TemporaryDirectory() as tmp:
            home=Path(tmp); self.fixture(home); lock=home/'Painel/.manager.lock'; lock.mkdir(); (lock/'pid').write_text("1234"); before=set(home.rglob("*"))
            r=subprocess.run(['bash','manager/manager.sh','--listar-projetos-nativo'],cwd=ROOT,env=dict(os.environ,HOME=tmp),capture_output=True,timeout=10)
            self.assertEqual(r.returncode,0,r.stderr); self.assertIn(b'Meu Site',r.stdout); self.assertEqual(set(home.rglob('*')),before); self.assertEqual((lock/'pid').read_text(),'1234')
    def test_list_refuses_pending_update(self):
        import shutil
        with tempfile.TemporaryDirectory() as tmp:
            home=Path(tmp)/"home"; self.fixture(home)
            manager=Path(tmp)/"manager"; shutil.copytree(ROOT/"manager",manager)
            (manager/".updates/.pending-update").touch()
            r=subprocess.run(["bash",str(manager/"manager.sh"),"--listar-projetos-nativo"],env=dict(os.environ,HOME=str(home)),capture_output=True,timeout=10)
            self.assertEqual(r.returncode,3); self.assertEqual(r.stdout,b"")
    def test_selected_project_revalidated(self):
        with tempfile.TemporaryDirectory() as tmp:
            home=Path(tmp); projects=self.fixture(home)
            script='''source manager/modules/core.sh
source manager/modules/runtime_detect.sh
source manager/modules/projects.sh
tela_projeto(){ printf 'OPEN:%s\\n' "$1"; }
warn(){ echo rejected; }; pause(){ :; }
projeto_nativo_abrir "$1"; if projeto_nativo_abrir "$2"; then exit 1; fi
if projeto_nativo_abrir "$3"; then exit 1; fi
'''
            r=subprocess.run(['bash','-euo','pipefail','-c',script,'test',str(projects/'Projeto $(echo NAO)'),str(projects/'externo'),str(home/'externo')],cwd=ROOT,env=dict(os.environ,HOME=tmp),capture_output=True,text=True,timeout=10)
            self.assertEqual(r.returncode,0,r.stderr)
            self.assertEqual(r.stdout.splitlines(),['OPEN:'+str(projects/'Projeto $(echo NAO)'),'rejected','rejected'])
    def test_native_routes(self):
        script='''source manager/modules/app.sh
importar_projeto(){ echo import; }; menu_restaurar_backup_projeto(){ echo restore; }; menu_exclusao_painel(){ echo organize; }; projeto_nativo_abrir(){ printf '%s\\n' "$1"; }
for r in projetoimportar projetorestaurar projetoorganizar projetoabrir; do painel_rota_valida "$r"; painel_abrir_rota "$r" 'a b'; done
if main --painel projetoabrir; then exit 1; fi
if main --painel projetoimportar extra; then exit 1; fi
'''
        r=subprocess.run(['bash','-euo','pipefail','-c',script],cwd=ROOT,capture_output=True,text=True,timeout=10)
        self.assertEqual(r.returncode,0,r.stderr);self.assertEqual(r.stdout.splitlines()[:4],['import','restore','organize','a b'])
    def test_native_ui_readonly_and_fallback(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        for marker in ['--listar-projetos-nativo','ProcessBuilder','uai-project-list','"1.0.154"','"projetoabrir", entry.path','Pesquisar pelo nome ou pasta','dialog.isShowing()','project == null ? new String[]','"--painel", route, project','direct ? "projetoimportar" : "projetos"']:
            self.assertIn(marker,s)
        self.assertIn('Painel/.manager.lock',s)
