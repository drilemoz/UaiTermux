#!/data/data/com.termux/files/usr/bin/bash
###############################################################################
# manager.sh — Gerenciador de Projetos para Termux — Versão 1.0.165
#
# Gerencia importação, listagem, teste (detecção de stack + instalação
# automática de dependências) e execução de projetos frontend/backend
# diretamente no Termux (Android).
#
# Desenvolvedor: Adriedson Aparecido Lemos
###############################################################################

set -Euo pipefail

# Se o Manager for iniciado a partir de uma pasta que foi removida em outra
# operação/sessão, o shell pode ficar com um CWD inválido e emitir repetidamente
# "getcwd(): No such file or directory". Recupera somente nesse caso, sem
# alterar o diretório normal do usuário quando ele ainda existe.
if ! pwd -P >/dev/null 2>&1; then
    cd "${HOME:-/}" 2>/dev/null || cd /
fi

MANAGER_VERSION="1.0.165"
MANAGER_DEVELOPER="Adriedson Aparecido Lemos"
MANAGER_REPOSITORY="https://github.com/drilemoz/UaiTermux"
MANAGER_LICENSE="Uso livre conforme o repositório"
MANAGER_CHANNEL="Estável"
FIRST_RUN_FILE="$HOME/.manager_ready"
FIRST_RUN_STATE_FILE="$HOME/.manager_first_run.state"

# Garante um locale UTF-8, se disponível — necessário para que ${#string}
# conte caracteres (não bytes) e para que os cálculos de largura das caixas
# funcionem corretamente com emojis/acentos. Em ambientes sem locale UTF-8,
# o script continua funcionando, só com alinhamento levemente menos preciso.
if command -v locale >/dev/null 2>&1; then
    # Enumerate once; avoid an extra subprocess/pipeline on each graphical query.
    manager_locales="$(locale -a 2>/dev/null || true)"
    if grep -qi '^C\.utf8$\|^C\.UTF-8$' <<< "$manager_locales"; then
        export LC_ALL=C.UTF-8
    elif grep -qi '^en_US\.utf8$\|^en_US\.UTF-8$' <<< "$manager_locales"; then
        export LC_ALL=en_US.UTF-8
    fi
    unset manager_locales
fi


BASE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODULES_DIR="$BASE_DIR/modules"
SELF_PATH="$BASE_DIR/manager.sh"

MODULOS_OBRIGATORIOS=(
    core.sh config.sh ui.sh import.sh projects.sh runtime.sh
    termux.sh linux.sh diagnostics.sh updater.sh settings.sh help.sh app.sh
)

carregar_modulos() {
    local modulo caminho
    for modulo in "${MODULOS_OBRIGATORIOS[@]}"; do
        caminho="$MODULES_DIR/$modulo"
        if [ ! -r "$caminho" ]; then
            printf 'Erro: módulo obrigatório ausente ou ilegível: %s\n' "$caminho" >&2
            exit 1
        fi
        # shellcheck source=/dev/null
        source "$caminho"
    done
}

# Recuperação de uma atualização completa interrompida antes do commit.
# O marcador fica na área privada da instalação, não em Downloads.
recuperar_atualizacao_interrompida() {
    local journal="$BASE_DIR/.updates/.pending-update" arquivo backup
    [ -f "$journal" ] || return 0
    IFS= read -r arquivo < "$journal" || true
    if [[ ! "$arquivo" =~ ^manager_backup_[0-9]{8}_[0-9]{6}\.tar\.gz$ ]]; then
        printf 'ERRO: marcador de atualização inválido. Nenhum arquivo foi alterado.\n' >&2
        return 1
    fi
    backup="$BASE_DIR/.updates/$arquivo"
    if [ ! -f "$backup" ] || ! tar -tzf "$backup" >/dev/null 2>&1; then
        printf 'ERRO: backup de recuperação ausente ou corrompido: %s\n' "$backup" >&2
        return 1
    fi
    printf 'Recuperando atualização interrompida a partir de %s...\n' "$arquivo" >&2
    # O arquivo é gerado localmente antes da troca. Manter o marcador permite
    # tentar novamente caso o Android encerre o processo durante esta operação.
    rm -rf -- "$BASE_DIR/modules" || return 1
    if ! tar -xzf "$backup" -C "$BASE_DIR"; then
        printf 'ERRO: recuperação incompleta. Marcador preservado para nova tentativa.\n' >&2
        return 1
    fi
    rm -f -- "$journal" || return 1
    printf 'Backup anterior recuperado. Recarregando o Manager...\n' >&2
    return 0
}

# Consulta isolada e somente leitura: não inicia setup, lock, logs ou atualizações.
if [ "${1:-}" = --listar-projetos-nativo ]; then
    [ "$#" -eq 1 ] || exit 2
    [ ! -e "$BASE_DIR/.updates/.pending-update" ] || exit 3
    source "$MODULES_DIR/core.sh"
    source "$MODULES_DIR/runtime_detect.sh"
    source "$MODULES_DIR/projects.sh"
    projetos_nativo_listar
    [ ! -e "$BASE_DIR/.updates/.pending-update" ] || exit 3
    exit 0
fi

# Preferências gráficas: sem iniciar menus ou operações de rede.
if [ "${1:-}" = --settings-nativo ]; then
    [ "$#" -eq 2 ] || exit 2
    [ ! -e "$BASE_DIR/.updates/.pending-update" ] || exit 3
    source "$MODULES_DIR/core.sh"
    source "$MODULES_DIR/config.sh"
    source "$MODULES_DIR/settings_native.sh"
    settings_native_main "$2"
    exit $?
fi

# Ponte SSH gráfica: não inicia menus, setup ou recuperação automática.
if [ "${1:-}" = --ssh-nativo ]; then
    [ "$#" -eq 2 ] || exit 2
    [ ! -e "$BASE_DIR/.updates/.pending-update" ] || { printf '%s\n' 'Atualização pendente. Abra o Manager clássico.'; exit 3; }
    source "$MODULES_DIR/core.sh"
    source "$MODULES_DIR/projects_aws.sh"
    source "$MODULES_DIR/projects_ssh_easy.sh"
    source "$MODULES_DIR/projects_ssh_help.sh"
    source "$MODULES_DIR/ssh_native.sh"
    ssh_native_main "$2"
    exit $?
fi

# Atalhos gráficos nunca entram na recuperação enquanto outro Manager opera.
if [ "${1:-}" = --painel ] && [ -d "$HOME/Painel/.manager.lock" ]; then
    printf '%s\n' 'Manager em uso. Termine a operação anterior e saia pelo menu 0.' >&2
    exit 1
fi

# Sem carregar submódulos potencialmente incompletos.
if [ -f "$BASE_DIR/.updates/.pending-update" ]; then
    if recuperar_atualizacao_interrompida; then
        exec bash "$BASE_DIR/manager.sh" "$@"
    else
        exit 1
    fi
fi

carregar_modulos
main "$@"
