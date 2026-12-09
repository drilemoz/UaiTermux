import subprocess, unittest, re
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent

class NativeServerTests(unittest.TestCase):
    def shell(self, code):
        r=subprocess.run(['bash','-euo','pipefail','-c',code],cwd=ROOT,capture_output=True,text=True,timeout=10)
        self.assertEqual(r.returncode,0,r.stdout+r.stderr)
        return r.stdout.splitlines()

    def test_direct_service_routes(self):
        self.assertEqual(self.shell('''source manager/modules/app.sh
meusite_executar_atalho() { echo "site $1"; }
aws_diagnosticar() { echo al-check; }
aws_atualizar_alsistemas() { echo al-update; }
ssh_help_diagnose() { echo ssh-check; }
aws_abrir_terminal() { echo ssh-terminal; }
pause() { echo pause; }
for route in iguatamaverificar iguatamaatualizar alverificar alatualizar servidortestar servidorterminal; do
 painel_rota_valida "$route"; painel_abrir_rota "$route"
done
'''),['site --check','pause','site --update','pause','al-check','al-update','ssh-check','pause','ssh-terminal'])

    def test_service_failure_does_not_retry_update(self):
        self.assertEqual(self.shell('''source manager/modules/app.sh
meusite_executar_atalho() { echo "$1"; return 1; }
warn() { echo warning; }
pause() { echo pause; }
painel_abrir_rota iguatamaatualizar
'''),['--update','warning','pause'])

    def test_graphical_buttons_use_fixed_routes_and_fallback(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        panel=s.split('private static void showServer(',1)[1].split('private static void serverButton(',1)[0]
        self.assertEqual(panel.count('serverButton('),5)
        for value in ['"iguatamaverificar" : "alverificar") : service','"iguatamaatualizar" : "alatualizar") : service','direct ? "servidortestar" : "ssh"','direct ? "servidorterminal" : service','"1.0.152"','Nenhuma conexão é iniciada nesta tela']:
            self.assertIn(value,panel)
        self.assertNotIn('open(',panel)
        self.assertIn('showSsh(a, client, () -> showServer(a, client, service))',panel)
        self.assertNotIn('new Thread',panel)
        self.assertIn('if (open(a, client, route)) dialog.dismiss()',s)

    def test_ssh_and_update_safety_unchanged(self):
        aws=(ROOT/'manager/modules/projects_aws.sh').read_text()
        site=(ROOT/'manager/modules/projects_meusite.sh').read_text()
        self.assertIn('StrictHostKeyChecking=yes',aws)
        self.assertIn('aws_validar_config || return 1',site)
        self.assertIn('--check|--patch|--update',site)
