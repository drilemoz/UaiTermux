# Assistente compartilhado pelos atualizadores AWS. Executado em Bash, inclusive
# quando o shell interativo do telefone é Fish. Nunca transfere a chave privada.
ssh_easy_tools() {
    if ! command -v ssh >/dev/null || ! command -v ssh-keygen >/dev/null; then
        info "Instalando OpenSSH..."
        pkg install openssh -y || return 1
    fi
}

ssh_easy_endpoint() {
    [[ "$1" =~ ^[a-zA-Z0-9][a-zA-Z0-9.-]{0,252}$ && "$2" =~ ^[a-z_][a-z0-9_-]*$ && "$3" =~ ^[0-9]{1,5}$ ]] && ((10#$3 >= 1 && 10#$3 <= 65535))
}

ssh_easy_id() {
    local fp tmp
    [[ "$1" =~ ^[A-Za-z0-9+/]{68}$ ]] || return 1
    tmp=$(mktemp) || return 1
    if ! printf 'ssh-ed25519 %s\n' "$1" > "$tmp" || ! fp=$(ssh-keygen -lf "$tmp" 2>/dev/null); then
        rm -f "$tmp"; return 1
    fi
    rm -f "$tmp"
    [[ "$fp" == *"(ED25519)" ]] || return 1
    printf '%s\n' "$fp" | awk '{print $2}'
}

ssh_easy_blob() {
    ssh_easy_id "$1" >/dev/null
}

ssh_easy_prepare_key() {
    aws_carregar_config
    [ ! -L "$HOME/.ssh" ] || { error "Pasta SSH é um link; operação recusada."; return 1; }
    (umask 077; mkdir -p "$HOME/.ssh" && chmod 700 "$HOME/.ssh") || return 1
    if [ -e "$AWS_KEY" ] || [ -L "$AWS_KEY" ]; then
        aws_validar_config || return 1
        return 0
    fi
    AWS_KEY="$HOME/.ssh/iguatamaonline"
    [ ! -e "$AWS_KEY" ] && [ ! -L "$AWS_KEY" ] && [ ! -e "$AWS_KEY.pub" ] && [ ! -L "$AWS_KEY.pub" ] || { error "Arquivos existentes preservados. Confira em Configuração avançada."; return 1; }
    info "Uma chave exclusiva será guardada na área privada do Termux."
    info "Para atualizações automáticas ela será criada sem senha; proteja o celular com bloqueio de tela."
    [ "${1:-}" = confirmado ] || confirmar_acao "Criar chave neste celular?" s || return 1
    local tmp
    tmp=$(mktemp -d "$HOME/.ssh/.uai-key-XXXXXX") || return 1
    if (umask 077; ssh-keygen -q -t ed25519 -N '' -C Uai-Termux -f "$tmp/key" && ln "$tmp/key" "$AWS_KEY" && ln "$tmp/key.pub" "$AWS_KEY.pub"); then
        rm -rf -- "$tmp"
        aws_salvar_config || return 1
        ok "Chave criada. Nenhuma chave anterior foi substituída."
    else
        rm -rf -- "$tmp"
        error "Não foi possível criar todos os arquivos; nenhuma chave existente foi substituída."
        return 1
    fi
}

ssh_easy_public_blob() {
    local line type blob rest
    # Deriva da chave privada local, evitando usar um .pub antigo ou trocado.
    line=$(ssh-keygen -y -f "$AWS_KEY") || return 1
    read -r type blob rest <<< "$line"
    [[ "$type" = ssh-ed25519 ]] && ssh_easy_blob "$blob" || return 1
    printf '%s\n' "$blob"
}

ssh_easy_share() {
    local value="$1"
    printf '\n%s\n\n' "$value"
    if command -v termux-clipboard-set >/dev/null && command -v timeout >/dev/null; then
        if printf '%s' "$value" | timeout 4 termux-clipboard-set >/dev/null 2>&1; then
            info "Copiado. Cole na conversa entre seus aparelhos."
        else
            info "Selecione e copie a linha acima."
        fi
    else
        info "Selecione e copie a linha acima."
    fi
}

ssh_easy_request() {
    cabecalho_tela "📱 Configurar este celular" "1 de 2 — Enviar código ao aparelho antigo"
    ssh_easy_tools && ssh_easy_prepare_key "${1:-}" || return 1
    if aws_ssh 'true' >/dev/null 2>&1; then
        aws_salvar_config || return 1
        ok "Este celular já está autorizado. Os dois atualizadores podem usar a conexão."
        return 0
    fi
    local blob
    blob=$(ssh_easy_public_blob) || { error "A chave não é ED25519 ou está inacessível. Use a configuração avançada."; return 1; }
    ssh_easy_share "UAI-PEDIDO1 $blob"
    info "No celular antigo, abra Central SSH > Autorizar outro celular e cole o código."
    info "Volte aqui e escolha Recebi o código de autorização."
}

ssh_easy_authorize() {
    cabecalho_tela "🔑 Autorizar outro celular" "Use somente um código recebido de um aparelho seu"
    ssh_easy_tools || return 1
    aws_carregar_config; aws_validar_config || return 1
    if [ "$#" -eq 3 ] && [ "$3" != "$AWS_USER@$AWS_HOST:$AWS_PORT" ]; then
        error "Servidor mudou. Confira a configuração e tente novamente."; return 1
    fi
    aws_ssh 'true' || { error "Este celular precisa ter acesso ao servidor primeiro."; return 1; }
    local line tag blob extra name result hostblob id
    if [ "$#" -eq 3 ]; then
        line="$1"
    else
        printf 'Cole o código UAI-PEDIDO1: '
        IFS= read -r line || return 1
    fi
    read -r tag blob extra <<< "$line"
    [[ "$tag" = UAI-PEDIDO1 && -z "$extra" ]] && ssh_easy_blob "$blob" || { error "Código inválido. Copie a linha completa."; return 1; }
    if [ "$#" -eq 3 ]; then name="$2"; else
        printf 'Nome do novo celular (ex.: Moto-G60): '
        IFS= read -r name || return 1
    fi
    name=${name:-Novo-celular}
    [[ "$name" =~ ^[a-zA-Z0-9_-]{1,40}$ ]] || { error "Use até 40 letras, números, hífen ou sublinhado."; return 1; }
    id=$(ssh_easy_id "$blob") || return 1
    info "Novo aparelho: $name | $id"
    [ "$#" -eq 3 ] || confirmar_acao "Autorizar este aparelho a administrar $AWS_HOST?" || return 0
    # Parâmetros restritos a base64 e nome simples. O código remoto só acrescenta
    # a chave ao usuário autenticado, sem sudo e sem alterar o serviço SSH.
    result=$(aws_ssh "bash -s -- '$blob' '$name'" <<'REMOTE'
set -euo pipefail
umask 077
blob=$1; name=$2
[[ "$blob" =~ ^[A-Za-z0-9+/]{68}$ && "$name" =~ ^[a-zA-Z0-9_-]{1,40}$ ]]
tmp=$(mktemp)
trap 'rm -f "$tmp"' EXIT
printf 'ssh-ed25519 %s\n' "$blob" > "$tmp"
ssh-keygen -lf "$tmp" >/dev/null
read -r type hostblob rest < /etc/ssh/ssh_host_ed25519_key.pub
[[ "$type" = ssh-ed25519 && "$hostblob" =~ ^[A-Za-z0-9+/]{68}$ ]]
[ ! -L "$HOME/.ssh" ]
mkdir -p "$HOME/.ssh"; chmod 700 "$HOME/.ssh"
file="$HOME/.ssh/authorized_keys"
[ ! -L "$file" ] && [ ! -L "$HOME/.ssh/.uai-enroll.lock" ]
exec 9>"$HOME/.ssh/.uai-enroll.lock"
flock -x 9
touch "$file"; chmod 600 "$file"
if ! awk -v b="$blob" '{for(i=1;i<=NF;i++) if($i==b) found=1} END{exit !found}' "$file"; then
    backup=$(mktemp "$HOME/.ssh/authorized_keys.uai-backup.XXXXXX")
    cp "$file" "$backup"
    printf '\nssh-ed25519 %s %s\n' "$blob" "$name" >> "$file"
fi
printf '%s\n' "$hostblob"
REMOTE
    ) || { error "Autorização não confirmada. Confira o acesso e tente novamente."; return 1; }
    hostblob="$result"
    ssh_easy_blob "$hostblob" || { error "Identidade do servidor não reconhecida. Use o teste avançado."; return 1; }
    ok "Cadastro realizado ou já existente. Falta testar no novo celular."
    ssh_easy_share "UAI-OK1 $AWS_HOST $AWS_USER $AWS_PORT $id $hostblob"
    info "Envie esta linha de volta ao celular novo. Nenhuma chave privada foi enviada."
}

ssh_easy_finish() {
    cabecalho_tela "📱 Configurar este celular" "2 de 2 — Recebi o código de autorização"
    ssh_easy_tools || return 1
    aws_carregar_config
    local line tag host user port id hostblob extra blob own fp tmp target known
    if [ "$#" -eq 1 ]; then line="$1"; else
        printf 'Cole o código UAI-OK1 recebido do aparelho antigo: '
        IFS= read -r line || return 1
    fi
    read -r tag host user port id hostblob extra <<< "$line"
    [[ "$tag" = UAI-OK1 && -z "$extra" ]] && ssh_easy_endpoint "$host" "$user" "$port" && ssh_easy_blob "$hostblob" || { error "Código inválido."; return 1; }
    aws_validar_config || return 1
    blob=$(ssh_easy_public_blob) || return 1
    own=$(ssh_easy_id "$blob") || return 1
    [[ "$own" = "$id" ]] || { error "O código pertence a outra chave/aparelho."; return 1; }
    fp=$(ssh_easy_id "$hostblob") || return 1
    info "Servidor: $user@$host:$port | Identidade: $fp"
    [ "$#" -eq 1 ] || confirmar_acao "Recebeu este código diretamente do seu aparelho antigo e confia nele?" || return 0
    AWS_HOST="$host" AWS_USER="$user" AWS_PORT="$port"
    target="$host"; [ "$port" = 22 ] || target="[$host]:$port"
    known="$HOME/.ssh/known_hosts"
    [ ! -L "$known" ] || { error "known_hosts é um link; operação recusada."; return 1; }
    tmp=$(mktemp "$HOME/.ssh/.uai-host-XXXXXX") || return 1
    printf '%s ssh-ed25519 %s\n' "$target" "$hostblob" > "$tmp"
    # Teste antes de registrar confiança. Nunca desativa a verificação do host.
    if ! ssh -o BatchMode=yes -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes -o HostKeyAlgorithms=ssh-ed25519 -o GlobalKnownHostsFile=/dev/null -o UserKnownHostsFile="$tmp" -o ConnectTimeout=12 -p "$port" -i "$AWS_KEY" "$user@$host" true; then
        rm -f "$tmp"; error "Acesso não confirmado. Confira autorização, rede ou senha da chave (ssh-agent)."; return 1
    fi
    if [ -f "$known" ] && ssh-keygen -F "$target" -f "$known" >/dev/null 2>&1; then
        if ! ssh-keygen -F "$target" -f "$known" | awk -v b="$hostblob" '$2=="ssh-ed25519" && $3==b {found=1} END{exit !found}'; then
            rm -f "$tmp"; error "Identidade já registrada é diferente. Não foi substituída; confira manualmente."; return 1
        fi
    else
        (umask 077; printf '\n' >> "$known" && cat "$tmp" >> "$known" && chmod 600 "$known") || { rm -f "$tmp"; return 1; }
    fi
    rm -f "$tmp"
    aws_ssh 'true' || { error "O teste pelo atualizador falhou; configuração não confirmada."; return 1; }
    aws_salvar_config || return 1
    ok "Pronto! Iguatama Online e AL Sistemas estão configurados neste celular."
}

menu_ssh_easy() {
    while true; do
        menu_unificado "Acesso ao servidor" "Iguatama Online e AL Sistemas" \
            "[0] Voltar • Escolha o que deseja fazer" \
            "1|📱|Configurar este celular|Gera um código para o celular antigo" \
            "2|✅|Recebi a autorização|Cole o código recebido do celular antigo" \
            "3|🔑|Autorizar outro celular|Cole o código do celular novo" \
            "4|🔎|Testar acesso|Verificar conexão dos atualizadores" \
            "5|⚙️|Configuração avançada|Endereço, usuário e chave SSH" \
            "6|🛟|Resolver problema de acesso|Diagnóstico, permissões e recuperação"
        ler_opcao || return 0
        case "$RESPOSTA_MENU" in
            1) ssh_easy_request || true; pause ;;
            2) ssh_easy_finish || true; pause ;;
            3) ssh_easy_authorize || true; pause ;;
            4) ssh_help_diagnose || true; pause ;;
            5) aws_configurar || true ;;
            6) menu_ssh_help ;;
            0) return 0 ;;
            *) warn "Opção inválida."; pause ;;
        esac
    done
}
