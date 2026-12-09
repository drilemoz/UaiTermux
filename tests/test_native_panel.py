import os
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT/'tools'))
import integrate

class NativePanelTests(unittest.TestCase):
    def shell(self, script):
        with tempfile.TemporaryDirectory() as tmp:
            result = subprocess.run(['bash','-euo','pipefail','-c',script], cwd=ROOT,
                                    env=dict(os.environ, HOME=tmp), capture_output=True, text=True, timeout=10)
            self.assertEqual(result.returncode, 0, result.stdout+result.stderr)
            return result.stdout

    def test_every_native_button_routes_to_existing_menu(self):
        source = (ROOT/'integration/UaiManagerPanel.java').read_text()
        routes = re.findall(r'^\s*\{"[^"\n]+", "[^"\n]+", "([a-z]+)"\}', source, re.M)
        expected = {'iguatama':'menu_aws_meusite', 'alsistemas':'menu_aws_alsistemas',
            'ssh':'menu_ssh_easy', 'projetos':'menu_projetos_inicio', 'execucao':'menu_processos_ativos',
            'arquivos':'menu_explorer', 'atualizacoes':'atualizar_manager_local',
            'ferramentas':'menu_ferramentas_inicio', 'configuracoes':'menu_configuracoes',
            'ajuda':'menu_ajuda_guiada','inicio':'menu_principal'}
        self.assertEqual(len(routes),len(expected))
        self.assertEqual(set(routes),set(expected))
        script = 'source manager/modules/app.sh\n'
        for name in expected.values():
            script += f'{name}() {{ echo {name}; }}\n'
        for route in routes:
            script += f'painel_rota_valida {route}; painel_abrir_rota {route}\n'
        self.assertEqual(self.shell(script).splitlines(),[expected[r] for r in routes])

    def test_invalid_route_is_rejected(self):
        self.shell('''source manager/modules/app.sh
if painel_rota_valida 'iguatama; touch BAD'; then exit 1; fi
if painel_abrir_rota '$(touch BAD)'; then exit 1; fi
if main --painel 'unknown'; then exit 1; fi
if main --painel; then exit 1; fi
if main --painel ssh extra; then exit 1; fi
''')

    def test_native_lock_never_replaces_active_lock(self):
        self.shell('''source manager/modules/core.sh
mkdir -p "$INSTANCE_LOCK"
printf 'existing' > "$INSTANCE_LOCK/pid"
MANAGER_PAINEL_NATIVO=true
kill() { echo 'unexpected kill' >&2; exit 9; }
if adquirir_bloqueio; then exit 1; fi
[[ $(cat "$INSTANCE_LOCK/pid") == existing ]]
rm -r "$INSTANCE_LOCK"
adquirir_bloqueio
[[ $(cat "$INSTANCE_LOCK/pid") == $$ ]]
liberar_bloqueio
[[ ! -e "$INSTANCE_LOCK" ]]
''')

    def test_no_injection_and_patch_fails_closed(self):
        java=(ROOT/'integration/UaiManagerPanel.java').read_text()
        self.assertIn('new String[] {script.getAbsolutePath(), "--painel", route}',java)
        self.assertIn('service.createTermuxSession(',java)
        self.assertIn('service.getTermuxSessionsSize() >= 8',java)
        self.assertIn('Painel/.manager.lock',java)
        self.assertNotIn('getTerminalSession().write(',java)
        self.assertNotIn('Runtime.getRuntime()',java)
        base='    private static String withSessionsButton(String configuredKeys) throws JSONException {\n        if ("KEYBOARD".equals(key)) {'
        modified=integrate.add_manager_panel_to_extra_keys_java(base)
        self.assertIn('withManagerButton(withSessionsButtonOnly(configuredKeys))',modified)
        self.assertIn('button.put("display", "UAI")',modified)
        self.assertEqual(modified.count('UaiManagerPanel.show('),1)
        with self.assertRaises(RuntimeError):
            integrate.add_manager_panel_to_extra_keys_java(base.replace('KEYBOARD','CHANGED'))
