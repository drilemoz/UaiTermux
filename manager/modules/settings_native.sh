# Native settings protocol: known keys only, stdin data, no sourcing user config.
settings_keys=(CORES_ATIVADAS MENU_COMPACTO DESCRICOES_ATIVADAS ICONES_ATIVADOS EXCLUSOES_PADRAO DESTINO_IMPORTACAO_PADRAO CONFLITO_PADRAO CONFIRMAR_COPIA LIMPAR_TEMPORARIOS_AUTO ABRIR_NAVEGADOR_AUTO CONFIRMAR_EXECUCAO MOSTRAR_LOG_FALHA TEMPO_DETECTAR_PORTA DIAGNOSTICO_NA_ABERTURA LOG_MAX_MB PAUSA_ERRO_SEGUNDOS MODO_ECONOMICO AUTO_UPDATE_ENABLED GITHUB_BRANCH_PADRAO)
settings_validate() {
    local key="$1" value="$2" min max
    case "$key" in
        CORES_ATIVADAS|MENU_COMPACTO|DESCRICOES_ATIVADAS|ICONES_ATIVADOS|CONFIRMAR_COPIA|LIMPAR_TEMPORARIOS_AUTO|ABRIR_NAVEGADOR_AUTO|CONFIRMAR_EXECUCAO|MOSTRAR_LOG_FALHA|DIAGNOSTICO_NA_ABERTURA|MODO_ECONOMICO|AUTO_UPDATE_ENABLED) [[ "$value" == true || "$value" == false ]]; return ;;
        DESTINO_IMPORTACAO_PADRAO) [[ "$value" =~ ^(perguntar|painel|projetos)$ ]]; return ;;
        CONFLITO_PADRAO) [[ "$value" =~ ^(perguntar|substituir|pular|renomear)$ ]]; return ;;
        GITHUB_BRANCH_PADRAO) [[ "$value" =~ ^[A-Za-z0-9._/-]{1,200}$ && "$value" != -* && "$value" != *..* && "$value" != */ && "$value" != /* ]]; return ;;
        EXCLUSOES_PADRAO) [[ ${#value} -le 512 && "$value" != *[[:cntrl:]]* && "$value" != *\"* ]]; return ;;
        TEMPO_DETECTAR_PORTA) min=5; max=120 ;;
        LOG_MAX_MB) min=1; max=100 ;;
        PAUSA_ERRO_SEGUNDOS) min=0; max=5 ;;
        *) return 1 ;;
    esac
    [[ "$value" =~ ^(0|[1-9][0-9]{0,2})$ ]] && (( value >= min && value <= max ))
}
settings_fail() { printf '%s\n' "$*" >&2; return 1; }
settings_safe() {
    [ ! -L "$PAINEL_DIR" ] && [ ! -L "$CONFIG_FILE" ] || return 1
    if [ -e "$CONFIG_FILE" ]; then
        [ -f "$CONFIG_FILE" ] && [ -O "$CONFIG_FILE" ] && [ "$(stat -c %h "$CONFIG_FILE")" = 1 ] && [ "$(stat -c %s "$CONFIG_FILE")" -le 65536 ] || return 1
    fi
}
settings_revision() {
    if [ -f "$CONFIG_FILE" ]; then sha256sum < "$CONFIG_FILE" | cut -d ' ' -f1; else printf 'absent\n'; fi
}
settings_native_main() {
    local action="$1" rev expected line key value temp='' count=0 k
    local -A current=() changes=()
    [[ "$action" == read || "$action" == write ]] || return 2
    export MANAGER_PAINEL_NATIVO=true
    umask 077
    settings_safe || { settings_fail 'Arquivo de preferências inseguro ou muito grande.'; return 1; }
    adquirir_bloqueio || return 3
    trap 'if [ -n "${settings_tmp:-}" ]; then rm -f -- "$settings_tmp"; fi; liberar_bloqueio || true' EXIT
    trap 'exit 143' TERM HUP; trap 'exit 130' INT
    settings_safe && [ ! -e "$BASE_DIR/.updates/.pending-update" ] || { settings_fail 'Configuração ou atualização indisponível.'; return 3; }
    rev=$(settings_revision) || return 1
    for k in "${settings_keys[@]}"; do current[$k]="${!k}"; done
    if [ -f "$CONFIG_FILE" ]; then
        while IFS= read -r line || [ -n "$line" ]; do
            key=${line%%=*}; [[ "$line" == *=* ]] || continue
            for k in "${settings_keys[@]}"; do
                [ "$k" = "$key" ] || continue
                value=${line#*=}; value=${value%\"}; value=${value#\"}
                current[$k]=$value; break
            done
        done < "$CONFIG_FILE"
    fi
    if [ "$action" = read ]; then
        printf 'UAI-SETTINGS1\t%s\n' "$rev"
        for k in "${settings_keys[@]}"; do
            value=${current[$k]}; settings_validate "$k" "$value" || { settings_fail "Preferência inválida: $k. Corrija no menu clássico."; return 1; }
            printf '%s\t%s\n' "$k" "$value"
        done
        return 0
    fi
    IFS= read -r expected && [ "$expected" = "$rev" ] || { settings_fail 'Preferências mudaram. Abra novamente a tela.'; return 4; }
    while IFS= read -r line || [ -n "$line" ]; do
        [[ "$line" == *$'\t'* && ${#line} -le 600 ]] || return 2
        key=${line%%$'\t'*}; value=${line#*$'\t'}
        settings_validate "$key" "$value" || { settings_fail 'Preferência ou valor inválido.'; return 2; }
        [[ ! ${changes[$key]+present} ]] || return 2
        changes[$key]=$value; count=$((count+1)); [ "$count" -le ${#settings_keys[@]} ] || return 2
    done
    [ "$count" -gt 0 ] || return 0
    settings_tmp=$(mktemp "$PAINEL_DIR/.manager.conf.uai.XXXXXX") || return 1
    if [ -f "$CONFIG_FILE" ]; then
        while IFS= read -r line || [ -n "$line" ]; do
            key=${line%%=*}; local replace=false
            for k in "${settings_keys[@]}"; do
                if [[ "$line" == *=* && "$key" == "$k" && ${changes[$k]+present} ]]; then replace=true; break; fi
            done
            [ "$replace" = true ] || printf '%s\n' "$line" >> "$settings_tmp" || return 1
        done < "$CONFIG_FILE"
    fi
    for k in "${settings_keys[@]}"; do
        [[ ${changes[$k]+present} ]] || continue
        printf '%s="%s"\n' "$k" "${changes[$k]}" >> "$settings_tmp" || return 1
    done
    settings_safe && [ "$(settings_revision)" = "$rev" ] || { settings_fail 'Preferências mudaram. Nada foi salvo.'; return 4; }
    mv -f -- "$settings_tmp" "$CONFIG_FILE" || return 1
    settings_tmp=''
    printf 'UAI-SETTINGS-SAVED\n'
}
