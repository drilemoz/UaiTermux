import subprocess
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent

class InternalMenuTests(unittest.TestCase):
    def bash(self, script):
        r = subprocess.run(['bash', '-euo', 'pipefail', '-c', script], cwd=ROOT, capture_output=True, text=True, timeout=15)
        self.assertEqual(r.returncode, 0, r.stdout + r.stderr)
        return r.stdout

    def test_compact_and_preferences(self):
        self.bash(r'''
source manager/modules/config.sh
source manager/modules/ui.sh
C_BOLD= C_RESET= C_DIM= C_CYAN= C_WHITE=
ui_buffer_flush(){ :; }; tela_limpar(){ :; }
ICONES_ATIVADOS=false
out=$(menu_unificado 'Atualizações' 'App: alpha.14 | Manager: 1.0.149' '[0] Voltar • [N] Próxima' '1|🔎|Verificar novas versões|Descrição completa e caminho muito longo /a/b/c/d' 'N||Próxima página|')
[[ "$out" == *'[1] Verificar novas versões'* && "$out" == *'Descrição completa e caminho muito longo /a/b/c/d'* && "$out" == *'[N] Próxima'* && "$out" == *'[0] Voltar'* ]]
[[ "$out" != *╭* && "$out" != *🔎* ]]
DESCRICOES_ATIVADAS=false
out=$(menu_unificado 'Atualizações' '' '[0] Voltar' '1|🔎|Verificar novas versões|Descrição opcional')
[[ "$out" != *'Descrição opcional'* ]]
ICONES_ATIVADOS=true
out=$(menu_unificado 'Atualizações' '' '[0] Voltar' '1|🔎|Verificar novas versões|')
[[ "$out" == *🔎* ]]
''')

    def test_classic_box_regression(self):
        self.bash('bash manager/tools/test-ui-box-containment.sh')

    def test_menu_reader_and_eof(self):
        self.bash(r'''
source manager/modules/ui.sh
ui_preparar_prompt(){ :; }
ler_opcao <<< '   3  '
[[ "$RESPOSTA_MENU" == 3 ]]
ler_opcao <<< ' ? '
[[ "$RESPOSTA_MENU" == '?' ]]
ler_opcao <<< '  '
[[ -z "$RESPOSTA_MENU" ]]
RESPOSTA_MENU=7
if ler_opcao </dev/null; then exit 1; fi
[[ -z "$RESPOSTA_MENU" ]]
''')

    def test_config_persistence_and_old_config(self):
        self.bash(r'''
source manager/modules/config.sh
CONFIG_FILE=$(mktemp); trap 'rm -f "$CONFIG_FILE"' EXIT
printf 'ICONES_ATIVADOS=false\nDESCRICOES_ATIVADAS=false\n' > "$CONFIG_FILE"
carregar_config
[[ "$MENU_COMPACTO" == true && "$ICONES_ATIVADOS" == false && "$DESCRICOES_ATIVADAS" == false ]]
MENU_COMPACTO=false; salvar_config
MENU_COMPACTO=true; carregar_config
[[ "$MENU_COMPACTO" == false && "$ICONES_ATIVADOS" == false ]]
''')
