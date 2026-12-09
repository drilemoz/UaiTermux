import subprocess, unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent

class NativeSshTests(unittest.TestCase):
    def shell(self, code):
        r = subprocess.run(['bash','-euo','pipefail','-c',code], cwd=ROOT, capture_output=True, text=True, timeout=10)
        self.assertEqual(r.returncode,0,r.stdout+r.stderr)
        return r.stdout.splitlines()

    def test_direct_routes(self):
        routes = dict(sshrequest='ssh_easy_request', sshfinish='ssh_easy_finish', sshauthorize='ssh_easy_authorize', sshdiagnose='ssh_help_diagnose', sshreuse='ssh_help_reuse_key', sshrepair='ssh_help_repair_permissions', sshrecover='ssh_help_no_device', sshadvanced='aws_configurar')
        script='source manager/modules/app.sh\npause() { echo pause; }\n'
        script+=''.join(f'{fn}() {{ echo {fn}; }}\n' for fn in routes.values())
        script+=''.join(f'painel_rota_valida {r}; painel_abrir_rota {r}\n' for r in routes)
        expected=[]
        for r,fn in routes.items():
            expected.append(fn)
            if r!='sshadvanced': expected.append('pause')
        self.assertEqual(self.shell(script),expected)

    def test_failed_authorization_never_retries(self):
        self.assertEqual(self.shell('''source manager/modules/app.sh
ssh_easy_authorize() { echo authorize; return 1; }
pause() { echo pause; }
painel_abrir_rota sshauthorize
if painel_rota_valida 'sshauthorize;bad'; then exit 1; fi
'''),['authorize','pause'])

    def test_graphical_steps_and_fallback(self):
        s=(ROOT/'integration/UaiManagerPanel.java').read_text()
        panel=s.split('private static void showSsh(',1)[1].split('private static String managerVersion(',1)[0]
        for label in ['Este é meu celular novo','Este celular já tem acesso','UAI-PEDIDO1','UAI-OK1','Recuperar acesso','"1.0.153"','direct ? route : "ssh"']:
            self.assertIn(label,panel)
        for route in ['sshrequest','sshfinish','sshauthorize','sshdiagnose','sshreuse','sshrepair','sshrecover','sshadvanced']:
            self.assertIn('"'+route+'"',panel)
        self.assertEqual(panel.count('open(a, client,'),2)
        self.assertIn('UaiSshNative.show(a, back',panel)
        self.assertIn('"1.0.159"',panel)
        self.assertIn('button.setOnClickListener(v -> { if (open(',panel)
        self.assertNotIn('new Thread',panel)
        self.assertNotIn('Runtime.getRuntime',panel)
        self.assertIn('showSsh(activity, client, () -> show(activity, client))',s)

    def test_pairing_security_retained(self):
        s=(ROOT/'manager/modules/projects_ssh_easy.sh').read_text()
        for value in ['StrictHostKeyChecking=yes','"$own" = "$id"','authorized_keys.uai-backup.XXXXXX','confirmar_acao "Autorizar este aparelho','Nenhuma chave privada foi enviada']:
            self.assertIn(value,s)
