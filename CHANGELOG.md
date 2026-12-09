## 0.1.0-alpha.21 — 2026-12-09

- Central gráfica de configurações e ajuda: categorias de aparência, pastas, importação, execução, comportamento, Fish, atalhos e GitHub.
- Resumo local de Android, Manager, Bash, pasta de projetos, espaço livre e existência do bloqueio; atualização manual, sem ler logs ou conectar à rede.
- Quinze novas rotas fixas para ajustes e diagnósticos existentes; alterações, exportação e confirmações continuam no terminal. Manager anterior a 1.0.156 abre os menus tradicionais.
- Compilação Android e teste no aparelho pendentes; nenhum acesso ao servidor é iniciado pelo painel.

## 0.1.0-alpha.20 — 2026-12-09

- Explorador gráfico em UAI > Meus arquivos, com quatro locais: Downloads, projetos, pasta pessoal e armazenamento compartilhado (quando autorizado).
- Listagem assíncrona somente de metadados, busca local, navegação por pastas, dez itens por página, detalhes de tamanho e data e atualização da lista. Exibe até 1.000 itens por pasta; arquivos ocultos, links simbólicos e itens especiais ficam fora da lista gráfica.
- Ações de copiar, mover, renomear, excluir e criar pastas continuam no explorador do terminal, aberto na pasta selecionada após nova validação do caminho e bloqueio normal do Manager. Manager anterior a 1.0.155 abre o explorador clássico.
- Nenhum conteúdo de arquivo é lido ou executado pelo painel. Compilação e teste no Android pendentes; permissões de armazenamento do Android continuam necessárias.

## 0.1.0-alpha.19 — 2026-12-09

- Central gráfica de projetos no painel UAI: listagem assíncrona da descoberta real do Manager, pesquisa local pelo nome ou pasta, oito projetos por página e atualização da lista.
- Seleção direta por argumento separado, com nova validação do projeto sob o bloqueio do Manager; importação, restauração, execução e organização usam os fluxos de terminal existentes.
- Consulta somente leitura sem inicialização do Manager, sem rede e sem executar código do projeto. Limite de 500 projetos, 1 MiB e 15 segundos de consulta (+2 s para interrupção). Manager anterior a 1.0.154 abre os menus tradicionais.
- Interface nativa Android e execução real no dispositivo ainda precisam de validação. Nenhum projeto é alterado ao listar.

## 0.1.0-alpha.18 — 2026-12-09

- Assistente gráfico SSH pelo painel UAI e pelos dois serviços: escolha celular novo, celular autorizado, teste ou recuperação.
- Etapas de pareamento com instruções e oito rotas fixas para os assistentes já existentes; nenhuma conexão ao abrir a tela. Confirmações, códigos públicos e validação da identidade permanecem no terminal.
- Manager anterior a 1.0.153 usa o menu SSH tradicional. Não copia, exporta ou revoga chaves privadas e não contorna o bloqueio de operações. Recuperação pela AWS continua orientada.

## 0.1.0-alpha.17 — 2026-12-09

- Central gráfica para Iguatama Online e AL Sistemas, com seis botões em cada serviço: verificar funcionamento, atualizar, testar SSH, configurar acesso, abrir terminal e opções avançadas.
- Rotas diretas fixas reutilizam os fluxos existentes, incluindo confirmação de atualização e verificação obrigatória da identidade SSH. Nenhuma conexão ou alteração remota ao abrir o painel.
- Managers anteriores a 1.0.152 abrem os menus anteriores. A interface continua usando sessões independentes e o bloqueio de operações.

## 0.1.0-alpha.16 — 2026-12-09

- Central gráfica de atualizações pelo botão UAI: versões instaladas, consulta HTTPS assíncrona das Releases, estados de disponibilidade e botões separados para APK e Manager.
- A consulta é somente leitura, valida o formato dos metadados e limita a resposta. Downloads e confirmação continuam nos instaladores existentes, que consultam novamente e verificam SHA-256. ZIP e histórico permanecem acessíveis.
- Se o Manager local não oferecer as novas rotas, o painel abre a central de texto anterior. Nenhuma sessão ativa é encerrada.

## 0.1.0-alpha.15 — 2026-12-09

- Botão UAI na barra de teclas abre painel nativo Android com 11 atalhos tocáveis e descrição de cada ferramenta.
- Cada ação abre uma sessão Termux própria com argumento fixo `--painel`, sem injetar comandos no terminal atual.
- Se o Manager já estiver aberto, use SESS, termine a operação e saia pelo menu 0. O painel não encerra operações nem ignora o bloqueio.
- Menus internos e confirmações continuam no terminal; conversão integral para interface gráfica e testes no aparelho permanecem pendentes.

## 0.1.0-alpha.14 — 2026-12-09

- Central "Preciso de ajuda" (atalho H) para acesso, atualização, projetos, pacotes e relatórios.
- Diagnóstico SSH guiado, com mensagens distintas para autorização, rede, DNS, identidade do servidor, chave e permissões.
- Correção confirmada de permissões de arquivos privados locais; bloqueia links e chaves fora de ~/.ssh. Reutilização de chave existente sem copiar segredos.
- Recuperação orientada pela AWS quando o aparelho antigo não está disponível. Sem desativar validação de identidade, excluir chaves ou alterar o servidor automaticamente.

## 0.1.0-alpha.13 — 2026-12-09

- Renderizador compartilhado de menus internos em listas compactas, sem molduras nem truncamento de opções.
- Preferência persistida para restaurar a aparência clássica; descrições e ícones continuam configuráveis.
- Rótulos mais claros na central SSH, atualizações, configurações e diagnósticos.
- Entrada tolera espaços nas opções; mantém números, atalhos e confirmações originais.

## 0.1.0-alpha.12 — 2026-12-09

- Central de servidores com estado local da chave, teste explícito e terminal SSH verificado.
- Menus compactos de Iguatama Online e AL Sistemas, mantendo os números anteriores.
- Projetos locais paginados (8 por página), importação, restauração e limpeza na mesma central; ações existentes preservadas.
- Nenhuma conexão automática ao navegar; nenhuma alteração nas chaves ou nos scripts de implantação.

## 0.1.0-alpha.11 — 2026-12-09

- Novo início compacto com sete categorias, acesso direto aos servidores e atalhos S/C/?.
- Submenus simples para projetos, servidores e ferramentas; menu clássico preservado.
- Sem consulta de projetos e processos a cada retorno ao início.
- Atualizador e chaves SSH preservados.

## 0.1.0-alpha.10 — 2026-12-09

- Releases GitHub com APK universal de assinatura permanente, Manager ZIP e SHA-256. APK temporário permanece apenas nos Artifacts.
- Central de atualizações: consulta, download e instalação guiada; mantém ZIP local e branch main em opções avançadas.
- APK esperado 0.118.0+uai.10 (118010), Manager 1.0.145.

## 0.1.0-alpha.9 — 2026-12-09

- Central SSH compartilhada: gerar pedido no celular novo, autorizar no antigo e confirmar acesso com identidade do servidor verificada.
- APK esperado: `0.118.0+uai.9`, versionCode `118009`; Manager 1.0.144.

## 0.1.0-alpha.8 — 2026-12-03

- Corrige a interrupção da execução #1 por ausência de `KEYSTORE_BASE64`: modo de teste gera chave privada temporária quando nenhum Secret existe.
- Mantém a assinatura permanente com os quatro Secrets; configuração parcial ou inválida continua falhando explicitamente.
- Assinatura temporária não permite atualização entre execuções; chave e senha não são publicadas.
- APK esperado: `0.118.0+uai.8`, versionCode `118008`; Manager 1.0.143 inalterado.

## 0.1.0-alpha.7 — 2026-12-03

- Uai Termux: unifica a base Android alpha.6 com Manager 1.0.142, atualizado para 1.0.143, em `manager/`.
- Preserva build SDK 36, assinatura privada, SESS, tema, Fish e progresso real.
- APK mantém temporariamente `com.termux`; migração para `alsistemas.uaitermux` bloqueada por bootstrap e pacotes nativos.

# Histórico

## 0.1.0-alpha.6 (2026-11-09)
- Adicionado botão **SESS** ao fim da primeira fileira de teclas extras do Termux. Abre/fecha a gaveta nativa com as sessões abertas sem gesto lateral, reutilizando a ação `DRAWER` existente.
- Aplicação em memória inclusive com teclas personalizadas, sem editar `termux.properties`; evita duplicação caso `DRAWER` já esteja configurado. Mantém teclas e sessões existentes.
- Integração protegida por âncoras exatas no `TermuxTerminalExtraKeys.java`, com testes de aplicação, não duplicação e rollback em mudanças incompatíveis.
- Versão `0.1.0-alpha.6`, build `6`, APK esperado `0.118.0+tm.6` (`versionCode=118006`); compilação Gradle e validação de interface no Android pendentes.

## 0.1.0-alpha.5 (2026-10-19)
- Integrado TermuxManager **1.0.133** em substituição ao 1.0.128; 147 arquivos do manifesto original verificados por SHA-256; snapshot ZIP fixado (d411f6f1d3cd8b641c7f1366805df8b1f7ab650ae0c3a2d6343a418a002cf510).
- Incorporadas mudanças 1.0.129–1.0.133: phpMyAdmin/MariaDB, Central de execução, navegador/importação simplificada e [T] Iniciar tudo com verificações de serviços e projeto escolhido.
- Preservados ajustes personalizados do Manager (Fish opcional no assistente, indicador honesto para pkg/apt), barra azul PowerShell, ícone terminal/engrenagem, instalador Java idempotente e assinatura privada.
- Versões sincronizadas: BUILD_NUMBER=5, versionName 0.118.0+tm.5, versionCode 118005.
- Proteção das instalações gerenciadas: atualização apenas de arquivos reconhecidos e não modificados; dados de projetos, configurações e serviços existentes permanecem fora do bundle.
- APK ainda requer compilação via GitHub Actions e validação física, especialmente das novas opções de serviços.

## 0.1.0-alpha.4 (2026-10-18)
- Atualizado o Manager offline de 1.0.126 para 1.0.128 com verificação de 142 arquivos do manifesto.
- Barra física de teclas extras nativa do Termux agora acompanha o azul PowerShell (#012456); Gboard/SwiftKey não são alterados.
- Corrigido o instalador Android para migrar instalações gerenciadas: atualiza somente arquivos que ainda correspondem aos hashes da versão anterior, preserva arquivos modificados e registra novo índice para upgrades futuros. Suporta migração da alpha.3.
- Assistente inicial pergunta (padrão Sim) se o usuário quer tornar o Fish automático; configura sugestões e shell padrão apenas se autorizado. Usuários que concluíram antes não têm seu shell modificado.
- Indicador do pkg durante operações ficou indeterminado com log em tempo real, não apresenta progresso fictício; prompts interativos voltam ao terminal real e o painel TUI é restaurado.
- Testes adicionais de migração e validação de overlays Bash; versionCode 118004.
- Não é um diálogo nativo Android: requer bridge Java/TUI específica e testes em dispositivo para isso.
- Build Android completo e validação física ainda pendentes.

## 0.1.0-alpha.3 (2026-10-18)
- Tema padrão azul do Windows PowerShell clássico `#012456`, texto `#CCCCCC`, cursor branco em `~/.termux/colors.properties` se ausente; preserva personalizações.
- Ícone original terminal + engrenagem com densidades e versões adaptativas/redondas; nome Termux Manager em recursos de tradução.
- Manager atualizado para snapshot offline 1.0.126 (138 arquivos verificados por SHA-256), armazenado em `vendor/` com arquivo SHA256SUMS; Termux fixado em `8629e632fcb95da272221be327db653fb24befe9`.
- Novo comando `manager-autostart` para habilitar/desabilitar e remover o bloco de autoinicialização sem apagar o restante da `.bash_profile`.
- Instalação garantida mesmo com `$PREFIX` já existente, em worker antes de liberar terminal; instalação idempotente e reparo somente dos arquivos ausentes em instalações identificadas como gerenciadas.
- Verificação SHA-256 individual de todas as entradas ZIP por índice de integridade incluído no APK, rejeitando entradas não declaradas, duplicadas e caminhos perigosos.
- Empacotamento estritamente limitado aos arquivos do `MANIFEST.json`, excluindo arquivos extras não declarados.
- Integração com validação prévia e rollback das alterações em erro de escrita; não altera o Termux quando um requisito de versão/âncora falha.
- Build exige assinatura própria por quatro GitHub Secrets e valida assinatura produzida com `apksigner`; removido fallback intencional da assinatura pública de testes.
- Ampliação de testes locais (simulações de reparo, hash, tema e entradas ZIP extras), sincronização para `BUILD_NUMBER=3` e documentação.
- **Pendente:** compilação Android completa pelo Actions, compatibilidade de atualização do Termux e teste físico dos recursos integrados.

## 0.1.0-alpha.2 (2026-10-14)
- Corrigido setup Android SDK do GitHub Actions: `setup-android@v3` tentava instalar SDK `tools`, removido do catálogo; atualizado para `setup-android@v4`, `packages: platform-tools`.
- Instalação explícita do NDK e SDK 36; testes Python/Java antes do Gradle; Artifacts separados de sucesso e falha.

## 0.1.0-alpha.1 (2026-10-14)
- Estrutura inicial para personalização do Termux sem alterar `com.termux`.
- Integração após bootstrap, comandos `manager`/`mm`, autoinicialização opcional, bundle offline.
- Corrigidos links antigos do repositório do Manager na cópia integrada.
