# Uai Termux 0.1.0-alpha.8

- Base Android alpha.6, com Manager 1.0.142 atualizado para 1.0.143 e incorporado a partir de `manager/`.
- Inclui as melhorias 1.0.134–1.0.142: assistentes AWS, seletores Downloads, chave SSH e atualizações do portal com migrações de schema.
- Mantém SESS, tema azul, Fish opcional, indicador real de pkg/apt e assinatura privada.
- APK esperado: `0.118.0+uai.8`, versionCode `118008`. Identificador efetivo `com.termux`; `alsistemas.uaitermux` depende de bootstrap e pacotes recompilados.
- Não há APK pré-compilado. Build e runtime Android ainda precisam ser validados.
- Corrige falha por ausência de Secrets: chave privada temporária para testes, permanente com os quatro Secrets. Chaves temporárias diferentes exigem instalação limpa.
