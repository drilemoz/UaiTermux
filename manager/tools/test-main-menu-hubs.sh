#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT_DIR/modules/app.sh"
source "$ROOT_DIR/modules/ui.sh"
# Stub operations; test actual menu routing and rendering without touching Android or AWS.
MANAGER_VERSION=1.0.150
C_BOLD= C_RESET= C_DIM= C_CYAN=
ui_buffer_flush() { :; }
tela_limpar() { :; }
ui_preparar_prompt() { :; }
# Keep real reader; strip its prompt/ANSI prefix in captured route output.
aws_status_local(){ printf "Estado local"; }
warn() { echo "UNEXPECTED: $*" >&2; return 1; }
pause() { :; }
for fn in ssh_help_diagnose aws_abrir_terminal menu_exclusao_painel menu_aws_meusite menu_aws_alsistemas menu_ssh_easy gerenciar_projetos importar_projeto menu_restaurar_backup_projeto menu_processos_ativos menu_explorer atualizar_manager_local menu_ambiente_hub menu_linux_celular menu_comandos_favoritos menu_painel_recursos verificar_ambiente_termux menu_configuracoes menu_ajuda_sobre_hub menu_ajuda_guiada; do
    eval "$fn() { printf 'ROUTE:%s\\n' '$fn'; }"
done
# Each number or shortcut invokes the appropriate existing handler.
output=$(menu_principal <<'INPUT'
1
1
2
3
4
5
0
2
1
2
3
4
5
0
3
4
5
6
1
2
3
4
5
0
7
?
H
S
0
INPUT
)
expected=$(printf 'ROUTE:%s\n' menu_aws_meusite menu_aws_alsistemas menu_ssh_easy ssh_help_diagnose aws_abrir_terminal gerenciar_projetos importar_projeto menu_restaurar_backup_projeto menu_processos_ativos menu_exclusao_painel menu_processos_ativos menu_explorer atualizar_manager_local menu_ambiente_hub menu_linux_celular menu_comandos_favoritos menu_painel_recursos verificar_ambiente_termux menu_configuracoes menu_ajuda_sobre_hub menu_ajuda_guiada menu_ssh_easy)
[[ $(grep -o 'ROUTE:[a-z_]*' <<< "$output") == "$expected" ]]
# Check rendering, shortcut visibility, no redraw loop on EOF.
output=$(menu_principal </dev/null)
for label in '[1] Meus servidores' '[2] Meus projetos' '[3] Executar aplicativos' '[4] Meus arquivos' '[5] Atualizações' '[6] Ferramentas' '[7] Configurações' '[?] Ajuda' '[H] Preciso de ajuda' '[S] Acesso SSH' '[C] Menu clássico' '[0] Sair'; do
    grep -Fxq "$label" <<< "$output"
done
# Classic menu dispatch, without rendering its legacy status probes.
menu_principal_classico() { printf 'ROUTE:classic\n'; }
output=$(printf 'C\n0\n' | menu_principal)
grep -Fq 'ROUTE:classic' <<< "$output"
echo 'OK: compact main menu, all routes, classic shortcut, EOF.'
