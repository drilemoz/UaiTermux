#!/usr/bin/env bash
# Reuse the Gradle cache; retry only recognizable transient transport failures.
set -euo pipefail
if (( $# == 0 )); then exit 2; fi
umask 077
log=$(mktemp "${RUNNER_TEMP:-${TMPDIR:-/tmp}}/uai-gradle.XXXXXXXX")
trap 'rm -f -- "$log"' EXIT
for attempt in 1 2 3; do
    echo "Gradle: tentativa $attempt/3"
    if "$@" 2>&1 | tee "$log"; then
        exit 0
    else
        statuses=("${PIPESTATUS[@]}")
        rc=${statuses[0]}
        if (( statuses[1] != 0 )); then exit "${statuses[1]}"; fi
    fi
    if (( attempt == 3 )) || ! grep -Eiq 'Received status code (429|502|503|504)([^0-9]|$)|Too Many Requests|java\.net\.(SocketTimeoutException|ConnectException)|Connection reset by peer' "$log"; then
        exit "$rc"
    fi
    delay=$((attempt * 60))
    echo "::warning::Falha transitória de rede no Gradle; nova tentativa em ${delay}s, mantendo cache e dependências originais."
    sleep "$delay"
done
