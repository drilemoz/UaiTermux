#!/data/data/com.termux/files/usr/bin/bash
# Integração de menu: atalho para o atualizador independente do IguatamaOnline.
# Não implementa implantação dentro do Manager; preserva as confirmações do shell.

meusite_executar_atalho() {
    local modo="$1" script="$BASE_DIR/tools/atualizar-meu-site-termux.sh"
    case "$modo" in
        --check|--patch|--update) ;;
        *) error "Modo inválido."; return 2 ;;
    esac
    if [ ! -f "$script" ] || [ -L "$script" ] || [ ! -r "$script" ]; then
        error "Atualizador do IguatamaOnline ausente/inseguro na instalação do Manager."
        return 1
    fi
    # Compartilha a configuração SSH já existente do Manager para a mesma EC2,
    # sem compartilhar chaves ou armazená-las no pacote.
    aws_carregar_config
    aws_validar_config || return 1
    info "Executando IguatamaOnline $modo em $AWS_USER@$AWS_HOST:$AWS_PORT"
    info "Destino de referência: ${MEUSITE_SITE:-/var/www/projetos/iguatamaonline}"
    # O script confirma ações de escrita e interrompe operações inseguras.
    MEUSITE_HOST="$AWS_HOST" MEUSITE_USER="$AWS_USER" MEUSITE_PORT="$AWS_PORT" \
      MEUSITE_KEY="$AWS_KEY" bash "$script" "$modo"
}

menu_aws_meusite() {
    while true; do
        menu_compacto "Iguatama Online" "Site hospedado na AWS" \
            "1|Verificar funcionamento" "2|Corrigir atualizador (avançado)" \
            "3|Atualizar site" "4|Configurar acesso SSH" \
            "5|Abrir terminal do servidor" "0|Voltar"
        ler_opcao || return 0
        case "$RESPOSTA_MENU" in
            1) meusite_executar_atalho --check || warn "Verificação falhou."; pause ;;
            2) meusite_executar_atalho --patch || warn "Patch não aplicado."; pause ;;
            3) meusite_executar_atalho --update || warn "Atualização não concluída. Consulte o log indicado acima."; pause ;;
            4) menu_ssh_easy ;;
            5) aws_abrir_terminal || true ;;
            0) return 0 ;;
            *) warn "Escolha um número do menu."; pause ;;
        esac
    done
}
