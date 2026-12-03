#!/usr/bin/env bash
# Source in the build shell; never export credentials to GitHub environment files.
prepare_signing() {
    local secret configured=0 missing=()
    for secret in KEYSTORE_BASE64 KEYSTORE_PASSWORD KEY_ALIAS KEY_PASSWORD; do
        if [[ -n "${!secret:-}" ]]; then
            configured=$((configured + 1))
        else
            missing+=("$secret")
        fi
    done
    if (( configured != 0 && configured != 4 )); then
        printf '::error::Configuração de assinatura incompleta. Secrets ausentes: %s\n' "${missing[*]}" >&2
        return 1
    fi
    umask 077
    TM_SIGNING_DIR="$(mktemp -d "${RUNNER_TEMP:-${TMPDIR:-/tmp}}/uai-signing.XXXXXXXX")" || return 1
    export TM_KEYSTORE_FILE="$TM_SIGNING_DIR/signing.p12"
    if (( configured == 4 )); then
        printf '%s' "$KEYSTORE_BASE64" | base64 --decode > "$TM_KEYSTORE_FILE" || return 1
        export KEYSTORE_PASSWORD KEY_ALIAS KEY_PASSWORD
        keytool -list -keystore "$TM_KEYSTORE_FILE" -storepass:env KEYSTORE_PASSWORD -alias "$KEY_ALIAS" >/dev/null || return 1
        TM_SIGNING_MODE=private
        unset KEYSTORE_BASE64
    else
        KEYSTORE_PASSWORD="$(python3 -c 'import secrets; print(secrets.token_hex(32))')" || return 1
        KEY_PASSWORD="$KEYSTORE_PASSWORD"
        KEY_ALIAS=uai-termux-test
        export KEYSTORE_PASSWORD KEY_PASSWORD KEY_ALIAS
        if [[ "${GITHUB_ACTIONS:-}" == true ]]; then
            printf '::add-mask::%s\n' "$KEYSTORE_PASSWORD"
        fi
        keytool -genkeypair -keystore "$TM_KEYSTORE_FILE" -storetype PKCS12 \
          -alias "$KEY_ALIAS" -keyalg RSA -keysize 3072 -validity 3650 \
          -dname 'CN=Uai Termux Test, O=AL Sistemas' \
          -storepass:env KEYSTORE_PASSWORD -keypass:env KEY_PASSWORD -noprompt || return 1
        TM_SIGNING_MODE=ephemeral-test
        echo '::warning::APK de teste com chave exclusiva desta execução. Não atualiza APKs assinados por outra chave. Configure os quatro Secrets para atualizações.'
    fi
    test -s "$TM_KEYSTORE_FILE" || return 1
    chmod 600 "$TM_KEYSTORE_FILE" || return 1
    export TM_SIGNING_MODE
}

cleanup_signing() {
    if [[ -n "${TM_SIGNING_DIR:-}" ]]; then
        rm -rf -- "$TM_SIGNING_DIR"
    fi
    unset TM_SIGNING_DIR TM_KEYSTORE_FILE KEYSTORE_PASSWORD KEY_PASSWORD KEY_ALIAS KEYSTORE_BASE64
}
