import os, subprocess, tempfile, unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent

class GuidedHelpTests(unittest.TestCase):
    def shell(self, script):
        with tempfile.TemporaryDirectory() as tmp:
            result=subprocess.run(['bash','-euo','pipefail','-c', '''
source manager/modules/projects_aws.sh
source manager/modules/projects_ssh_help.sh
info(){ printf '%s\n' "$*"; }; warn(){ info "$@"; }; error(){ info "$@"; }; ok(){ info "$@"; }
cabecalho_tela(){ :; }; caminho_home_relativo(){ echo "$1"; }; pause(){ :; }
'''+script],cwd=ROOT,env=dict(os.environ,HOME=tmp),text=True,capture_output=True,timeout=10)
            self.assertEqual(result.returncode,0,result.stdout+result.stderr)
            return result.stdout

    def test_classifications(self):
        self.shell(r'''
[[ $(ssh_help_classify 'REMOTE HOST IDENTIFICATION HAS CHANGED!') == host ]]
[[ $(ssh_help_classify 'Host key verification failed.') == host ]]
[[ $(ssh_help_classify 'Permission denied (publickey).') == authorization ]]
[[ $(ssh_help_classify 'Connection timed out') == network ]]
[[ $(ssh_help_classify 'Could not resolve hostname') == dns ]]
[[ $(ssh_help_classify 'Load key: invalid format') == key ]]
[[ $(ssh_help_classify 'agent refused operation') == agent ]]
[[ $(ssh_help_classify 'WARNING: UNPROTECTED PRIVATE KEY FILE!') == permissions ]]
[[ $(ssh_help_classify 'unrecognized') == unknown ]]
''')

    def test_readonly_diagnosis_and_missing_key(self):
        out=self.shell(r'''
ssh(){ :; }; ssh-keygen(){ :; }
aws_ssh(){ echo CALL >> "$HOME/calls"; [[ "$1" == true ]]; echo 'Permission denied (publickey).' >&2; return 255; }
if ssh_help_diagnose; then exit 1; fi
[[ ! -e "$HOME/calls" ]]
mkdir -m 700 "$HOME/.ssh"; printf 'TEST' > "$HOME/.ssh/iguatamaonline"; chmod 600 "$HOME/.ssh/iguatamaonline"
if ssh_help_diagnose; then exit 1; fi
[[ $(wc -l < "$HOME/calls") == 1 ]]
[[ $(cat "$HOME/.ssh/iguatamaonline") == TEST && ! -e "$AWS_CONFIG_FILE" ]]
aws_ssh(){ [[ "$1" == true ]]; }
ssh_help_diagnose
''')
        self.assertIn('não tem a chave',out); self.assertIn('recusou a chave',out); self.assertIn('Acesso confirmado',out)

    def test_permissions_repair_requires_confirmation_and_rejects_links(self):
        self.shell(r'''
mkdir -m 755 "$HOME/.ssh"; key="$HOME/.ssh/iguatamaonline"; printf 'TEST' > "$key"; chmod 644 "$key"
confirmar_acao(){ return 1; }
ssh_help_repair_permissions
[[ $(stat -c %a "$key") == 644 ]]
confirmar_acao(){ [[ "$1" == 'Corrigir permissões neste celular?' ]]; }
ssh_help_repair_permissions
[[ $(stat -c %a "$key") == 600 && $(stat -c %a "$HOME/.ssh") == 700 && $(cat "$key") == TEST ]]
rm "$key"; printf 'OTHER' > "$HOME/outside"; chmod 644 "$HOME/outside"; ln -s "$HOME/outside" "$key"
if ssh_help_repair_permissions; then exit 1; fi
[[ $(stat -c %a "$HOME/outside") == 644 ]]
rm "$key"; ln "$HOME/outside" "$key"
if ssh_help_repair_permissions; then exit 1; fi
[[ $(stat -c %a "$HOME/outside") == 644 ]]
''')

    def test_help_menu_routes(self):
        out=self.shell(r'''
menu_compacto(){ :; }; ler_opcao(){ IFS= read -r RESPOSTA_MENU; }
for fn in menu_ssh_help atualizar_manager_local menu_logs_projetos verificar_ambiente_termux menu_central_diagnosticos; do
  eval "$fn() { echo '$fn'; }"
done
menu_ajuda_guiada <<'INPUT'
1
2
3
4
5
0
INPUT
menu_ajuda_guiada </dev/null
''')
        self.assertEqual(out.splitlines(),['menu_ssh_help','atualizar_manager_local','menu_logs_projetos','verificar_ambiente_termux','menu_central_diagnosticos'])

    def test_recovery_guidance_has_no_remote_action(self):
        out=self.shell('aws_ssh(){ exit 99; }; ssh_help_no_device')
        self.assertIn('console.aws.amazon.com/ec2/',out); self.assertIn('não pode liberar um aparelho sozinho',out)
