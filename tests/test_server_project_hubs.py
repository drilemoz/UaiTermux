import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

class HubTests(unittest.TestCase):
    def run_shell(self, code):
        result = subprocess.run(['bash', '-euc', code], cwd=ROOT, text=True, capture_output=True, timeout=10)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        return result.stdout

    def test_projects_pagination_import_empty_and_eof(self):
        out = self.run_shell(r'''
source manager/modules/projects.sh
menu_compacto(){ printf '%s\n' "$@"; }
ler_opcao(){ IFS= read -r RESPOSTA_MENU; }
nome_amigavel_projeto(){ NOME_PROJETO="${1##*/}"; }
descobrir_entradas(){ PROJETOS_ENCONTRADOS=(); for i in {1..10}; do PROJETOS_ENCONTRADOS+=("/tmp/project$i|local"); done; }
tela_projeto(){ echo "OPEN:$1"; }
importar_projeto(){ echo IMPORT; }
menu_restaurar_backup_projeto(){ echo RESTORE; }
menu_exclusao_painel(){ echo CLEAN; }
feedback_curto(){ echo INVALID; }
gerenciar_projetos <<'INPUT'
n
2
p
8
b
r
l
0
INPUT
descobrir_entradas(){ PROJETOS_ENCONTRADOS=(); }
gerenciar_projetos </dev/null
''')
        for value in ['OPEN:/tmp/project10','OPEN:/tmp/project8','IMPORT','RESTORE','CLEAN','0 projeto(s) - página 1/1']:
            self.assertIn(value,out)

    def test_ssh_status_is_local_and_interactive_terminal_strict(self):
        out = self.run_shell(r'''
source manager/modules/projects_aws.sh
aws_carregar_config(){ AWS_HOST=example.test; AWS_USER=ubuntu; AWS_PORT=22; AWS_KEY=/tmp/test-key; }
aws_validar_config(){ return 0; }
ssh(){ printf 'SSH:%s\n' "$*"; }
info(){ :; }; warn(){ :; }; pause(){ :; }
aws_status_local; echo
aws_abrir_terminal
aws_validar_config(){ return 1; }
aws_status_local; echo
if aws_abrir_terminal; then exit 1; fi
''')
        self.assertEqual(out.count('SSH:'),1)
        self.assertIn('StrictHostKeyChecking=yes',out)
        self.assertIn('ubuntu@example.test',out)
        self.assertIn('ainda não testado',out)
        self.assertIn('precisa de configuração',out)

    def test_legacy_site_dispatch(self):
        result = subprocess.run(['bash', 'manager/tools/test-meusite-atalho-136.sh'], cwd=ROOT, capture_output=True, text=True, timeout=10)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
