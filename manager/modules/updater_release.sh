# Atualizações publicadas após compilação e assinatura permanente.
UAI_RELEASE_ROOT='https://github.com/drilemoz/UaiTermux/releases'
UAI_RELEASE_BUILD=''
UAI_RELEASE_MANAGER=''
UAI_RELEASE_TAG=''
UAI_RELEASE_ZIP_SHA=''
UAI_RELEASE_APK_SHA=''

uai_release_parse() {
    local schema tag build version ziphash apkhash extra
    [ "$(wc -l < "$1")" -eq 1 ] || return 1
    IFS=$'\t' read -r schema tag build version ziphash apkhash extra < "$1" || return 1
    [[ "$schema" == 1 && "$build" =~ ^[1-9][0-9]{0,2}$ && "$tag" == "v0.1.0-alpha.$build" && "$version" =~ ^[0-9]{1,5}\.[0-9]{1,5}\.[0-9]{1,5}$ && "$ziphash" =~ ^[a-f0-9]{64}$ && "$apkhash" =~ ^[a-f0-9]{64}$ && -z "$extra" ]] || return 1
    UAI_RELEASE_BUILD="$build" UAI_RELEASE_MANAGER="$version" UAI_RELEASE_TAG="$tag"
    UAI_RELEASE_ZIP_SHA="$ziphash" UAI_RELEASE_APK_SHA="$apkhash"
}

uai_release_query() {
    local tmp rc=0
    UAI_RELEASE_BUILD='' UAI_RELEASE_MANAGER='' UAI_RELEASE_TAG=''
    tmp="$(mktemp "${TMPDIR:-/tmp}/uai-release.XXXXXXXX")" || return 1
    curl -fsSL --connect-timeout 4 --max-time 12 --max-filesize 4096 \
        "$UAI_RELEASE_ROOT/latest/download/uai-update.tsv" -o "$tmp" && uai_release_parse "$tmp" || rc=1
    rm -f -- "$tmp"
    return "$rc"
}

uai_app_build() {
    local v="${TERMUX_APP__VERSION_NAME:-${TERMUX_APP__APP_VERSION_NAME:-${TERMUX_VERSION:-}}}"
    [[ "$v" =~ ^0\.118\.0\+uai\.([1-9][0-9]{0,2})$ ]] || return 1
    printf '%s' "${BASH_REMATCH[1]}"
}

uai_release_download() (
    local filename="$1" digest="$2" target="$3" tmp
    tmp="$(mktemp "${target}.part.XXXXXXXX")" || return 1
    trap 'rm -f -- "$tmp"' EXIT
    trap 'exit 130' INT TERM
    ui_buffer_flush 2>/dev/null || true
    printf '\nBaixando %s... (Ctrl+C para cancelar)\n' "$filename"
    curl -fL --progress-bar --connect-timeout 10 --max-time 1800 \
        "$UAI_RELEASE_ROOT/download/$UAI_RELEASE_TAG/$filename" -o "$tmp" || return 1
    printf '%s  %s\n' "$digest" "$tmp" | sha256sum -c - >/dev/null || { printf 'Arquivo inválido. Download descartado.\n' >&2; return 1; }
    mv -f -- "$tmp" "$target"
)

uai_release_manager_install() {
    local dir="$BASE_DIR/.updates/releases" name
    versao_semver_maior "$UAI_RELEASE_MANAGER" "$MANAGER_VERSION" || { ok 'Manager já atualizado (ou versão mais nova instalada).'; pause; return 0; }
    mkdir -p "$dir" || return 1
    name="TermuxManager-v$UAI_RELEASE_MANAGER.zip"
    if ! uai_release_download "$name" "$UAI_RELEASE_ZIP_SHA" "$dir/$name"; then error 'Download não concluído. Tente novamente.'; pause; return 0; fi
    ATUALIZACAO_TIPO='github-release'
    instalar_pacote_manager "$dir/$name" || true
    ATUALIZACAO_TIPO=''
}

uai_release_apk_install() {
    local installed name dir target
    installed="$(uai_app_build || true)"
    if [ -n "$installed" ] && (( installed >= UAI_RELEASE_BUILD )); then ok 'Aplicativo já atualizado (ou versão mais nova instalada).'; pause; return 0; fi
    if ! check_storage_access; then pause; return 0; fi
    dir="$HOME/storage/downloads"
    [ -d "$dir" ] && [ -w "$dir" ] || { error 'Autorize o acesso a Downloads e tente novamente.'; pause; return 0; }
    name="Uai-Termux-alpha.$UAI_RELEASE_BUILD.apk"; target="$dir/$name"
    cabecalho_tela 'Atualizar aplicativo' 'O Android confirma a instalação'
    caixa_simples 'Antes de continuar' 'A atualização só funciona com a mesma assinatura.' 'Nunca desinstale o Termux para atualizar: isso apaga dados.' 'Se o Android recusar, mantenha a instalação atual.'
    rodape_atalhos '[1] Baixar APK  •  [0] Voltar'; ler_opcao
    [ "$RESPOSTA_MENU" = 1 ] || return 0
    if ! uai_release_download "$name" "$UAI_RELEASE_APK_SHA" "$target"; then error 'Download não concluído. Tente novamente.'; pause; return 0; fi
    ok "APK verificado e salvo em Downloads: $name"
    # Não ampliar permissões do Termux automaticamente.
    if command -v termux-open >/dev/null 2>&1 && linux_x11_compartilhamento_permitido && termux-open --view --content-type application/vnd.android.package-archive "$target"; then
        info 'Confirme Atualizar no Android. Não desinstale se houver erro.'
    else
        info "Abra Arquivos > Downloads > $name e toque em Atualizar."
    fi
    pause
}

uai_release_menu() {
    local installed status
    while true; do
        installed="$(uai_app_build || true)"
        status='Nenhuma consulta realizada'
        [ -z "$UAI_RELEASE_BUILD" ] || status="Disponível: alpha.$UAI_RELEASE_BUILD / Manager $UAI_RELEASE_MANAGER"
        menu_unificado 'Central de atualizações' "App: ${installed:+alpha.}${installed:-não identificado} | Manager: $MANAGER_VERSION | $status" \
            '[0] Voltar' \
            '1|🔎|Verificar novas versões|Procurar versões disponíveis' \
            '2|⬆|Atualizar aplicativo|Baixar e abrir a instalação Android' \
            '3|⬆|Atualizar Manager|Atualizar as ferramentas do terminal' \
            '4|📦|Outras formas de atualizar|Usar um ZIP, GitHub ou ver histórico'
        ler_opcao || return 0
        case "$RESPOSTA_MENU" in
            1|2|3)
                local choice="$RESPOSTA_MENU"
                ui_buffer_flush 2>/dev/null || true
                printf '\nConsultando versões publicadas...\n'
                if ! uai_release_query; then
                    warn 'Não há Release compatível disponível ou a conexão falhou.'
                    info 'Você pode usar Outras formas de atualizar para instalar o Manager por ZIP.'
                    pause; continue
                fi
                case "$choice" in
                    1) info "Última publicação: alpha.$UAI_RELEASE_BUILD / Manager $UAI_RELEASE_MANAGER"; pause ;;
                    2) uai_release_apk_install ;;
                    3) uai_release_manager_install ;;
                esac ;;
            4) atualizar_manager_avancado ;;
            0) return ;;
            *) feedback_curto 'Escolha 1, 2, 3, 4 ou 0.' ;;
        esac
    done
}

# Ações fixas do painel gráfico: consultar novamente antes de qualquer download.
uai_release_direct() {
    case "$1" in app|manager) ;; *) return 2 ;; esac
    ui_buffer_flush 2>/dev/null || true
    printf '\nConsultando versões publicadas...\n'
    if ! uai_release_query; then
        warn 'Não há Release compatível disponível ou a conexão falhou.'
        info 'Abra a central de atualizações para usar um ZIP.'
        pause
        return 0
    fi
    case "$1" in
        app) uai_release_apk_install ;;
        manager) uai_release_manager_install ;;
    esac
}

# Recebe somente versão e SHA-256, nunca caminho ou comando. O lock normal
# do Manager é adquirido em main antes desta rota; o instalador confirma e cria backup.
uai_release_native_manager() {
    local arg="${1:-}" version digest target
    if [[ ! "$arg" =~ ^([0-9]{1,5}\.[0-9]{1,5}\.[0-9]{1,5}):([a-f0-9]{64})$ ]]; then
        warn 'Dados do download inválidos.'; pause; return 1
    fi
    version="${BASH_REMATCH[1]}"; digest="${BASH_REMATCH[2]}"
    versao_semver_maior "$version" "$MANAGER_VERSION" || { warn 'Manager já atualizado.'; pause; return 1; }
    target="$HOME/../uai-downloads/manager/$digest/TermuxManager-v$version.zip"
    if [ ! -f "$target" ] || [ -L "$target" ] || ! printf '%s  %s\n' "$digest" "$target" | sha256sum -c - >/dev/null; then
        warn 'Arquivo não encontrado ou SHA-256 divergente.'; pause; return 1
    fi
    ATUALIZACAO_TIPO='github-release-nativo'
    instalar_pacote_manager "$target" || true
    ATUALIZACAO_TIPO=''
}
