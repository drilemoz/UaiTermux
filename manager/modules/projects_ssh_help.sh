# Assistência guiada: consultas sem alterações remotas; reparos locais com confirmação.
ssh_help_classify() {
    local msg="${1,,}"
    case "$msg" in
        *'remote host identification has changed'*|*'offending '*key*|*'host key verification failed'*|*'no '*host*'key is known'*) printf 'host' ;;
        *'unprotected private key'*|*'bad permissions'*|*'permissions are too open'*) printf 'permissions' ;;
        *'incorrect passphrase'*|*'passphrase'*|*'agent refused operation'*) printf 'agent' ;;
        *'permission denied'*publickey*|*'too many authentication failures'*) printf 'authorization' ;;
        *'could not resolve hostname'*|*'temporary failure in name resolution'*) printf 'dns' ;;
        *'connection timed out'*|*'operation timed out'*|*'network is unreachable'*|*'no route to host'*|*'connection refused'*|*'connection reset'*) printf 'network' ;;
        *'invalid format'*|*'error in libcrypto'*|*'load key'*) printf 'key' ;;
        *) printf 'unknown' ;;
    esac
}

ssh_help_diagnose() {
    cabecalho_tela 'Testar acesso ao servidor' 'Somente consulta; não atualiza o site'
    aws_carregar_config
    if ! command -v ssh >/dev/null || ! command -v ssh-keygen >/dev/null; then
        warn 'Falta instalar a ferramenta de conexão.'
        if confirmar_acao 'Instalar OpenSSH agora?'; then ssh_easy_tools || return 1; else return 1; fi
    fi
    if [ ! -f "$AWS_KEY" ]; then
        warn 'Este celular não tem a chave de acesso configurada.'
        info 'Escolha Configurar este celular na Central SSH ou Reutilizar chave existente.'
        return 1
    fi
    if ! aws_validar_config; then
        info 'Confira a configuração avançada. Para permissões, use Corrigir permissões locais.'
        return 1
    fi
    local result code
    info "Testando $AWS_USER@$AWS_HOST:$AWS_PORT..."
    # Mesma conexão não interativa usada pelos atualizadores. Não usa accept-new.
    if result=$(LC_ALL=C aws_ssh 'true' </dev/null 2>&1); then
        ok 'Acesso confirmado! Este celular pode conectar aos dois atualizadores.'
        return 0
    fi
    code=$(ssh_help_classify "$result")
    case "$code" in
        host) error 'Identidade do servidor não confirmada ou diferente da registrada.'; info 'Confirme a identidade por outro celular autorizado ou pela AWS. Não apague known_hosts. Use o código de autorização da Central SSH se for um novo aparelho.' ;;
        permissions) error 'Permissões da chave incorretas.'; info 'Use Corrigir permissões locais.' ;;
        agent) error 'A chave precisa de desbloqueio ou o agente SSH recusou a operação.'; info 'Use o terminal para desbloquear a chave no ssh-agent. Não remova a senha da chave.' ;;
        authorization) error 'O servidor recusou a chave deste celular.'; info 'No celular antigo, escolha Autorizar outro celular. Depois conclua aqui com Recebi a autorização. Se a chave tem senha, confira também o ssh-agent.' ;;
        dns) error 'Não foi possível localizar o servidor.'; info 'Confira o endereço em Configuração avançada e a internet do celular.' ;;
        network) error 'Não foi possível alcançar o servidor.'; info 'Confira internet, IP atual, porta SSH e estado da instância AWS. Não abra a porta para todos como tentativa de correção.' ;;
        key) error 'A chave não pôde ser lida.'; info 'Reutilize uma chave válida ou configure este celular com a ajuda de um aparelho autorizado.' ;;
        *) error 'Não foi possível confirmar o acesso.'; info 'Abra o teste técnico na Central de ajuda para obter mais detalhes.' ;;
    esac
    return 1
}

# Só corrige arquivos comuns, próprios, diretamente dentro da pasta privada SSH.
ssh_help_repair_permissions() {
    aws_carregar_config
    local dir="$HOME/.ssh" keyname="${AWS_KEY##*/}" links
    if [[ "$AWS_KEY" != "$dir/$keyname" ]] || [ -L "$dir" ] || [ ! -d "$dir" ] || [ ! -O "$dir" ] || [ ! -f "$AWS_KEY" ] || [ -L "$AWS_KEY" ] || [ ! -O "$AWS_KEY" ]; then
        error 'A chave não é um arquivo local seguro na pasta privada SSH. Nenhum arquivo foi alterado.'; return 1
    fi
    links=$(stat -c %h "$AWS_KEY" 2>/dev/null) || return 1
    [ "$links" = 1 ] || { error 'A chave tem outros vínculos. Correção automática recusada.'; return 1; }
    info 'Apenas a pasta SSH (700) e a chave selecionada (600) serão protegidas.'
    [ "${1:-}" = confirmado ] || confirmar_acao 'Corrigir permissões neste celular?' || return 0
    chmod 700 -- "$dir" && chmod 600 -- "$AWS_KEY" || { error 'Não foi possível ajustar as permissões.'; return 1; }
    ok 'Permissões locais corrigidas. Nenhuma chave foi substituída.'
    if [ "${1:-}" != confirmado ] && confirmar_acao 'Testar acesso agora?'; then ssh_help_diagnose || return 1; fi
}

ssh_help_reuse_key() {
    cabecalho_tela 'Reutilizar chave existente' 'Escolha uma chave que já está na pasta privada SSH'
    aws_carregar_config
    if ! aws_escolher_chave; then
        info 'Se não possui uma chave válida, use Configurar este celular ou a recuperação pela AWS.'; return 1
    fi
    aws_validar_config || return 1
    info 'A chave não será copiada, modificada ou enviada.'
    confirmar_acao 'Usar esta chave nos dois atualizadores?' || return 0
    aws_salvar_config || return 1
    ssh_help_diagnose
}

ssh_help_no_device() {
    cabecalho_tela 'Perdi o celular antigo' 'Recuperação de acesso'
    info '1. Se ainda possui uma chave privada autorizada, restaure-a na área privada do Termux e escolha Reutilizar chave existente.'
    info '2. Se não possui a chave, entre no console oficial da AWS: https://console.aws.amazon.com/ec2/'
    info '3. Selecione sua instância na região correta. Confira se há um método de acesso autorizado disponível (EC2 Instance Connect ou Session Manager).'
    info '4. Se nenhum método estiver disponível, siga a recuperação oficial da AWS com sua conta administrativa. A chave privada antiga não pode ser baixada novamente pela AWS.'
    info '5. Após recuperar o acesso, autorize uma nova chave. Revogue a chave do celular perdido somente depois de confirmar outro acesso funcional.'
    info 'O Manager não tem acesso à sua conta AWS e não pode liberar um aparelho sozinho.'
}

menu_ssh_help() {
    while true; do
        menu_compacto 'Resolver problema de acesso' 'Escolha o que aconteceu' \
            '1|O servidor não conecta (testar e explicar)' \
            '2|Corrigir permissões locais' '3|Reutilizar chave existente' \
            '4|Perdi o celular antigo' '5|Teste técnico detalhado' '0|Voltar'
        ler_opcao || return 0
        case "$RESPOSTA_MENU" in
            1) ssh_help_diagnose || true; pause ;;
            2) ssh_help_repair_permissions || true; pause ;;
            3) ssh_help_reuse_key || true; pause ;;
            4) ssh_help_no_device; pause ;;
            5) aws_testar_conexao || true ;;
            0) return 0 ;;
            *) warn 'Escolha um número do menu.'; pause ;;
        esac
    done
}

menu_ajuda_guiada() {
    while true; do
        menu_compacto 'Preciso de ajuda' 'Escolha o problema' \
            '1|Não consigo acessar meu servidor' '2|Não consigo atualizar o aplicativo ou Manager' \
            '3|Um projeto não abre ou apresenta erro' '4|Problema com o Termux ou pacotes' \
            '5|Relatórios e diagnósticos avançados' '0|Voltar'
        ler_opcao || return 0
        case "$RESPOSTA_MENU" in
            1) menu_ssh_help ;;
            2) atualizar_manager_local ;;
            3) menu_logs_projetos ;;
            4) verificar_ambiente_termux ;;
            5) menu_central_diagnosticos ;;
            0) return 0 ;;
            *) warn 'Escolha um número do menu.'; pause ;;
        esac
    done
}
