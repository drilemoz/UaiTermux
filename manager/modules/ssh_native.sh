# Ponte privada do APK: ações fechadas, entrada por stdin, nenhuma avaliação de comandos.
# O terminal continua usando suas próprias confirmações e funções de interface.
info() { printf '%s\n' "$*"; }
warn() { printf '%s\n' "$*"; }
error() { printf '%s\n' "$*" >&2; }
ok() { printf '%s\n' "$*"; }
cabecalho_tela() { :; }
confirmar_acao() { return 1; } # falha fechada para qualquer confirmação não prevista
ssh_easy_share() { printf '%s\n' "$1" >&3; } # somente códigos públicos, sem Termux:API
ssh_easy_tools() {
    command -v ssh >/dev/null && command -v ssh-keygen >/dev/null || {
        error 'OpenSSH indisponível. Use Instalar ferramenta SSH.'; return 1;
    }
}
ssh_native_safe_paths() {
    [ ! -L "$HOME/.ssh" ] && [ ! -L "$HOME/.ssh/known_hosts" ] &&
        [ ! -L "$HOME/.config" ] && [ ! -L "${AWS_CONFIG_FILE%/*}" ] && [ ! -L "$AWS_CONFIG_FILE" ] || {
        error 'Link simbólico em área SSH/configuração; operação recusada.'; return 1;
    }
    local known="$HOME/.ssh/known_hosts"
    if [ -e "$known" ] && { [ ! -f "$known" ] || [ ! -O "$known" ] || [ "$(stat -c %h "$known" 2>/dev/null)" != 1 ]; }; then
        error 'known_hosts não é um arquivo privado regular; operação recusada.'; return 1
    fi
    local name=${AWS_KEY##*/}
    [[ "$AWS_KEY" = "$HOME/.ssh/$name" && -n "$name" && "$name" != . && "$name" != .. && "$name" != *$'\n'* && "$name" != *$'\r'* && "$name" != *$'\t'* ]] && [ ! -L "$AWS_KEY" ] || {
        error 'Chave fora da pasta privada ou caminho inválido. Use configuração avançada.'; return 1;
    }
}
ssh_native_main() {
    local f count=0 action="$1" line='' name='' endpoint='' host='' user='' port='' key='' extra=''
    case "$action" in status|request|authorize|finish|diagnose|repair|configure|install) ;; *) return 2 ;; esac
    # Canal de dados públicos separado de mensagens/saída remota.
    exec 3>&1 1>&2
    export MANAGER_PAINEL_NATIVO=true SSH_ASKPASS_REQUIRE=never
    unset SSH_ASKPASS DISPLAY
    umask 077
    adquirir_bloqueio || return 3
    trap 'liberar_bloqueio || true' EXIT
    trap 'exit 143' TERM HUP
    trap 'exit 130' INT
    [ ! -e "$BASE_DIR/.updates/.pending-update" ] || { error 'Atualização pendente. Abra o Manager clássico.'; return 3; }
    if [ "$action" = install ]; then
        if ssh_easy_tools >/dev/null 2>&1; then ok 'OpenSSH já instalado.'; return 0; fi
        command -v pkg >/dev/null || { error 'Instalador de pacotes indisponível.'; return 1; }
        DEBIAN_FRONTEND=noninteractive pkg install -y openssh </dev/null >/dev/null 2>&1 || { error 'Não foi possível instalar OpenSSH. Confira a internet ou use o terminal.'; return 1; }
        ssh_easy_tools && ok 'OpenSSH disponível.'
        return
    fi
    aws_carregar_config
    if [ "$action" = status ]; then
        ssh_easy_endpoint "$AWS_HOST" "$AWS_USER" "$AWS_PORT" || { error 'Endereço inválido. Use configuração avançada.'; return 1; }
        printf 'UAI-STATUS1 %s %s %s\n' "$AWS_HOST" "$AWS_USER" "$AWS_PORT" >&3
        if ssh_native_safe_paths; then
            printf 'Chave selecionada: %s\n' "${AWS_KEY##*/}" >&3
            for f in "$HOME"/.ssh/*; do
                [ -f "$f" ] && [ ! -L "$f" ] || continue
                [[ "${f##*/}" =~ ^[A-Za-z0-9_.-]{1,120}$ ]] || continue
                grep -Eq '^-----BEGIN (OPENSSH |RSA |EC |DSA |ENCRYPTED )?PRIVATE KEY-----$' "$f" || continue
                printf 'UAI-KEY1 %s\n' "${f##*/}" >&3
                count=$((count+1)); [ "$count" -lt 40 ] || break
            done
        fi
        if ssh_easy_tools >/dev/null 2>&1; then printf 'OpenSSH disponível.\n'; else printf 'OpenSSH ainda não instalado.\n'; fi
        printf 'Conexão ainda não testada.\n'
        return 0
    fi
    if [ "$action" = configure ]; then
        IFS= read -r host && IFS= read -r user && IFS= read -r port && IFS= read -r key || return 2
        ssh_easy_endpoint "$host" "$user" "$port" || { error 'Endereço, usuário ou porta inválidos.'; return 2; }
        [[ "$key" =~ ^[A-Za-z0-9_.-]{1,120}$ && "$key" != . && "$key" != .. ]] || { error 'Nome de chave inválido.'; return 2; }
        if IFS= read -r extra || [ -n "$extra" ]; then return 2; fi
        AWS_HOST="$host" AWS_USER="$user" AWS_PORT="$((10#$port))" AWS_KEY="$HOME/.ssh/$key"
        ssh_native_safe_paths && aws_salvar_config && ok 'Configuração salva. Teste o acesso antes de usar o servidor.'
        return
    fi
    ssh_native_safe_paths || return 1
    ssh_easy_tools || return 1
    case "$action" in
        request) ssh_easy_request confirmado </dev/null ;;
        authorize)
            IFS= read -r line && IFS= read -r name && IFS= read -r endpoint || return 2
            if IFS= read -r extra || [ -n "$extra" ]; then return 2; fi
            [[ "$line" =~ ^UAI-PEDIDO1\ [A-Za-z0-9+/]{68}$ && "$name" =~ ^[A-Za-z0-9_-]{1,40}$ ]] || { error 'Pedido ou nome inválido.'; return 2; }
            [ "$endpoint" = "$AWS_USER@$AWS_HOST:$AWS_PORT" ] || { error 'Servidor mudou. Atualize a tela.'; return 2; }
            ssh_easy_authorize "$line" "$name" "$endpoint" </dev/null ;;
        finish)
            IFS= read -r line || return 2
            if IFS= read -r extra || [ -n "$extra" ]; then return 2; fi
            [ "${#line}" -le 512 ] || return 2
            ssh_easy_finish "$line" </dev/null ;;
        diagnose) ssh_help_diagnose </dev/null ;;
        repair) ssh_help_repair_permissions confirmado </dev/null ;;
    esac
}
