# Uai Termux | 0.1.0-alpha.30

## Alpha.30 — Navegação gráfica integrada e correção do início

- Uai Termux 0.1.0-alpha.30, Manager 1.0.165, BUILD_NUMBER=30, versionCode 118030, SDK 36.
- Telas principais de arquivos, projetos, servidores, SSH, configurações e atualizações usam janelas nativas de página inteira, com rolagem, áreas seguras, tema do sistema, ações compactas e retorno pelo botão do Android. Confirmações e avisos continuam modais.
- Início revisado: contraste, cartões com ícones coloridos, largura adaptativa, opção de abertura automática na configuração e terminal destacado. Opções avançadas de configuração recolhidas; ações de arquivos aparecem quando relevantes, e paginação desnecessária é ocultada.
- Por padrão, o launcher pode abrir o painel mesmo com sessões existentes. Ao terminar com sucesso uma sessão criada pelo painel, ainda selecionada e visível, o aplicativo volta ao início após a limpeza normal do Termux. A preferência pode ser desligada. Erros, sessões em segundo plano, troca de sessão ou ausência de outra sessão não provocam troca automática. Não encerra operações.
- A consulta de projetos é somente leitura mesmo com o Manager clássico aberto. Atualização pendente impede a consulta; operações de escrita, SSH, instalação e rotas clássicas mantêm seus bloqueios. O resultado é uma fotografia da listagem, não um snapshot transacional.
- Assinatura, workflow, dados e rotas anteriores preservados. O código inclui apenas fontes, sem APK nem credenciais. Compilação Android e renderização em aparelho pendentes.

# Uai Termux | 0.1.0-alpha.29

## Alpha.29 — Início compacto e área segura do Android

- Uai Termux 0.1.0-alpha.29, Manager 1.0.164, BUILD_NUMBER=29, versionCode 118029, SDK 36.
- Capturas reais da alpha.28 mostram cartões altos, margens de diálogo e botão Abrir terminal cortado pela navegação do Android.
- Janela nativa não flutuante, respeitando barras do sistema e recortes por WindowInsets no Android 11+; cabeçalho e botão do terminal fora da rolagem.
- Cartões horizontais com ícones de 20 dp, alturas mínimas de 56 dp com descrição e 48 dp sem descrição, textos menores sem truncamento forçado, menos espaçamento e colunas adaptadas ao tamanho da fonte.
- Mantidos os onze atalhos, preferências, menu clássico, assinatura, atualizador e sessões existentes. Manager incrementado sem mudança funcional. Validação visual em aparelho e compilação completa desta versão pendentes.

# Uai Termux | 0.1.0-alpha.28

## Alpha.28 — Correção do GitHub Actions (HTTP 429)

- Uai Termux 0.1.0-alpha.28, Manager 1.0.163, BUILD_NUMBER=28, versionCode 118028, SDK 36.
- Run #5: os 92 testes e instalador Java passaram; Gradle falhou na resolução de classpath (Maven Central HTTP 429), antes da compilação do código Android.
- Cache Gradle via setup-java, até três tentativas para falhas transitórias, pausas de 60/120 segundos e limite de dois workers; falhas não transitórias continuam fatais. Repositórios, versões de dependências, assinatura e publicação protegida preservados.
- Não resolve indisponibilidade persistente; nova execução GitHub Actions e teste no aparelho necessários.

# Uai Termux 0.1.0-alpha.27

## Alpha.27 — Otimização e estabilidade

- Uai Termux 0.1.0-alpha.27, Manager 1.0.162, BUILD_NUMBER=27, versionCode 118027, SDK 36.
- Listagem de arquivos com memória limitada a 1000 candidatos, preservando ordem e filtros; leitura tradicional para Android anterior à API 26. Limite de 10 mil itens por operação múltipla, incluindo subpastas; rejeita seleção de exclusão repetida/sobreposta antes de alterar dados.
- Início gráfico evita criar ícones e textos desnecessários, reduz altura dos cartões compactos; download usa conteúdo rolável e verificação SHA-256 cancelável, preservando o parcial. Janela inicial acessada somente após exibição.
- Bloqueio compartilhado no processo Android para arquivos, SSH e configurações; instalação do APK verifica operações nativas e lock do Manager antes de abrir instalador. Não é lock de sistema para escritores externos.
- Manager consulta lista de locales uma única vez; GitHub Actions confere manifesto de origem e sintaxe Bash completa antes da integração. SDK, identificador, upstream e assinatura permanente mantidos.
- Sem migração de dados ou remoção de funcionalidades. Compilação completa e testes reais Android 12–16 pendentes; testes locais descritos em TEST_REPORT.md.

# Uai Termux 0.1.0-alpha.26

## Alpha.26 — Configurações gráficas

- Uai Termux 0.1.0-alpha.26, Manager 1.0.161, BUILD_NUMBER=26, versionCode 118026, SDK 36.
- Configurações nativas em cinco grupos: aparência do Manager; importação e caminhos; execução; comportamento e atualizações; branch padrão do GitHub. 19 preferências existentes, interruptores, seletores e campos validados; aviso adicional para configurações de importação que reduzem proteção.
- Aparência da tela inicial: abertura automática, ícones e descrições dos cartões. Preferências do Android preservadas; tema do terminal não alterado.
- Consulta de caminhos protegidos e estado do atalho Downloads; escolha do destino padrão de importações. Configuração do endereço/usuário/porta/chave via assistente SSH gráfico já existente. Não há migração de caminhos, reconfiguração automática de storage, conta GitHub, Fish ou manutenção destrutiva via nova tela; opções clássicas mantidas.
- Ponte `--settings-nativo read|write` usa stdin, lista fechada de chaves, lock global, revisão SHA-256, gravação temporária privada e renomeação atômica. Preserva linhas desconhecidas e comentários, modifica somente campos alterados; rejeita links simbólicos/hardlinks, entradas inválidas e snapshots desatualizados. Não executa arquivo de configuração. Mudanças do Manager valem na próxima abertura.
- Manager anterior usa rotas clássicas. Sem alteração de chaves SSH, projetos, assinatura, SDK ou workflow. Compilação e testes Android pendentes.

## Alpha.25 — Operações gráficas de arquivos

- Uai Termux 0.1.0-alpha.25, Manager 1.0.160, BUILD_NUMBER=25, versionCode 118025, SDK 36.
- Marque itens na lista (seleção preservada entre páginas e pesquisas); em Ações, copie ou mova e navegue até o destino, inclusive outro local, para colar. Renomeie, crie pastas, exclua com confirmação definitiva e compartilhe um arquivo por vez pelo Android.
- Importe ZIP de Downloads diretamente para uma nova pasta ou extraia um ZIP selecionado. Sem sobrescrita; rejeita travessia de diretórios, nomes inválidos, ZIP corrompido e links locais; extração temporária com CRC, limite de 10 mil entradas, 64 níveis e 1 GiB descompactado. Entradas ZIP com atributos especiais são tratadas como arquivos comuns; conteúdo oculto interno é preservado, mas não listado diretamente.
- Pastas selecionadas incluem conteúdo oculto; exclusão permanente sem lixeira. Diretórios internos do Manager, chaves ocultas e links simbólicos não podem ser selecionados. Cópia, exclusão e movimentação múltiplas não são transações globais: falhas podem deixar itens já processados. Movimentação de pastas entre sistemas de arquivos depende do suporte do Android; use copiar e depois excluir se necessário.
- Compartilhamento por cache privado, até 128 MiB por arquivo, URI temporária somente leitura. Cópias antigas (>24h) são limpas na próxima operação de compartilhamento; o Android também pode limpar cache. Importação usa o acesso existente à pasta Downloads, sem SAF novo. A interface bloqueia operações simultâneas próprias e verifica o lock do Manager no início; não é isolamento contra processos externos concorrentes. Não há serviço em segundo plano.
- Explorador clássico, downloads, SSH, projetos, configuração e atualização anteriores preservados. Validação Android real pendente.


## Assistente SSH gráfico (alpha.24)

- Manager 1.0.159 e APK alpha.24: pedido, autorização e conclusão de pareamento, copiar/compartilhar somente códigos públicos, colar em campos, revisão do destino e impressão digital SHA-256 antes de confirmar.
- Diagnóstico, reparação de permissões, seleção de chave privada existente e configuração de endereço, usuário e porta em campos gráficos. Instalação explícita do OpenSSH e orientação de recuperação AWS; nenhuma conexão automática ao abrir o painel.
- Ponte `--ssh-nativo` com ações fechadas, dados por stdin, validação em Java e Bash, saída de protocolo separada dos diagnósticos, bloqueio global sem interromper operação anterior, processo fora da thread gráfica e tempo limite. Preserva o assistente clássico, códigos anteriores, verificação de identidade, backups e chaves existentes.
- Chaves protegidas por senha/agente SSH podem exigir desbloqueio pelo terminal; recuperação AWS exige acesso autorizado. Instalação do pacote e operações reais no Android/EC2 ainda não foram validadas. O APK e o Manager devem ser atualizados para usar as novas telas.

## Downloads gráficos (alpha.23)

- Transferência direta do GitHub Releases, com tamanho real, velocidade medida e barra determinada quando o servidor informa o total; sem porcentagem simulada.
- Cancelar, tentar novamente e retomar arquivos parciais em armazenamento privado; Range/Content-Range validados, reinício se o servidor não aceitar retomada. Fechar o diálogo cancela a operação; não é serviço de download em segundo plano.
- SHA-256 obrigatório, arquivos limitados a 512 MiB, redirecionamentos HTTPS restritos aos hosts oficiais. Arquivo incompleto não é instalado. Pacotes verificados permanecem na área privada para reutilização.
- APK: valida package ID, versionCode e assinatura instalada; FileProvider dedicado, autorização de instalação pelo Android se necessária. Não desinstalar para atualizar.
- Manager 1.0.158: download gráfico independente, revalidação do hash e handoff ao instalador transacional existente, com lock, confirmação e backup no terminal. Manager anterior usa o fluxo clássico. ZIP manual e terminal preservados.
- A assinatura de publicação e o GitHub Actions não foram alterados; compilação Android e validação no aparelho pendentes.

## Início gráfico integrado (alpha.22)

- Tela inicial nativa de tela cheia, com ícones, cartões responsivos em 1–3 colunas, seções Acesso rápido, Servidores e Gerenciar, versão local do Manager e aviso de operação em uso.
- Abertura automática apenas ao iniciar pelo ícone do aplicativo sem sessões existentes, com opção de desativar. A primeira sessão usa o login normal com `TERMUX_MANAGER_DISABLE_AUTOSTART=1` somente no ambiente dessa sessão; se os executáveis necessários não existirem, utiliza a inicialização original. Preferências e arquivos de shell não são alterados.
- Botão fixo Abrir terminal, atalho UAI existente e acesso pelo menu de contexto do terminal (Início UAI). Sessões existentes, modo failsafe, atalhos de nova sessão e menu completo preservados.
- Navegação reaproveita as 11 rotas existentes; downloads, alterações de arquivos, SSH e configurações que exigem confirmação ainda usam os fluxos anteriores. Nenhuma conexão, atualização ou operação destrutiva iniciada automaticamente pela tela.
- Manager 1.0.157 mantém a funcionalidade de 1.0.156; versão sincronizada, sem mudança nos módulos operacionais. Compilação Android e teste real pendentes.

**Validação local alpha.22:** 73 testes automatizados, 153 scripts Bash verificados com `bash -n` e teste Java do instalador aprovados. Consulte `TEST_REPORT.md`. Não houve compilação do APK nem teste no aparelho. Verifique o ZIP de código-fonte com `sha256sum -c SOURCE_SHA256SUMS` após extrair.

## Configurações e diagnósticos gráficos (alpha.21)

- Central gráfica de configurações e ajuda: categorias de aparência, pastas, importação, execução, comportamento, Fish, atalhos e GitHub.
- Resumo local de Android, Manager, Bash, pasta de projetos, espaço livre e existência do bloqueio; atualização manual, sem ler logs ou conectar à rede.
- Quinze novas rotas fixas para ajustes e diagnósticos existentes; alterações, exportação e confirmações continuam no terminal. Manager anterior a 1.0.156 abre os menus tradicionais.
- Compilação Android e teste no aparelho pendentes; nenhum acesso ao servidor é iniciado pelo painel.

## Explorador gráfico de arquivos (alpha.20)

- Explorador gráfico em UAI > Meus arquivos, com quatro locais: Downloads, projetos, pasta pessoal e armazenamento compartilhado (quando autorizado).
- Listagem assíncrona somente de metadados, busca local, navegação por pastas, dez itens por página, detalhes de tamanho e data e atualização da lista. Exibe até 1.000 itens por pasta; arquivos ocultos, links simbólicos e itens especiais ficam fora da lista gráfica.
- Ações de copiar, mover, renomear, excluir e criar pastas continuam no explorador do terminal, aberto na pasta selecionada após nova validação do caminho e bloqueio normal do Manager. Manager anterior a 1.0.155 abre o explorador clássico.
- Nenhum conteúdo de arquivo é lido ou executado pelo painel. Compilação e teste no Android pendentes; permissões de armazenamento do Android continuam necessárias.


## Gerenciador gráfico de projetos (alpha.19)

- Central gráfica de projetos no painel UAI: listagem assíncrona da descoberta real do Manager, pesquisa local pelo nome ou pasta, oito projetos por página e atualização da lista.
- Seleção direta por argumento separado, com nova validação do projeto sob o bloqueio do Manager; importação, restauração, execução e organização usam os fluxos de terminal existentes.
- Consulta somente leitura sem inicialização do Manager, sem rede e sem executar código do projeto. Limite de 500 projetos, 1 MiB e 15 segundos de consulta (+2 s para interrupção). Manager anterior a 1.0.154 abre os menus tradicionais.
- Interface nativa Android e execução real no dispositivo ainda precisam de validação. Nenhum projeto é alterado ao listar.

## Assistente gráfico SSH (alpha.18)

- Assistente gráfico SSH pelo painel UAI e pelos dois serviços: escolha celular novo, celular autorizado, teste ou recuperação.
- Etapas de pareamento com instruções e oito rotas fixas para os assistentes já existentes; nenhuma conexão ao abrir a tela. Confirmações, códigos públicos e validação da identidade permanecem no terminal.
- Manager anterior a 1.0.153 usa o menu SSH tradicional. Não copia, exporta ou revoga chaves privadas e não contorna o bloqueio de operações. Recuperação pela AWS continua orientada.


## Central gráfica de servidores

- Central gráfica para Iguatama Online e AL Sistemas, com seis botões em cada serviço: verificar funcionamento, atualizar, testar SSH, configurar acesso, abrir terminal e opções avançadas.
- Rotas diretas fixas reutilizam os fluxos existentes, incluindo confirmação de atualização e verificação obrigatória da identidade SSH. Nenhuma conexão ou alteração remota ao abrir o painel.
- Managers anteriores a 1.0.152 abrem os menus anteriores. A interface continua usando sessões independentes e o bloqueio de operações.


- Central gráfica de atualizações pelo botão UAI: versões instaladas, consulta HTTPS assíncrona das Releases, estados de disponibilidade e botões separados para APK e Manager.
- A consulta é somente leitura, valida o formato dos metadados e limita a resposta. Downloads e confirmação continuam nos instaladores existentes, que consultam novamente e verificam SHA-256. ZIP e histórico permanecem acessíveis.
- Se o Manager local não oferecer as novas rotas, o painel abre a central de texto anterior. Nenhuma sessão ativa é encerrada.

- Botão UAI na barra de teclas abre painel nativo Android com 11 atalhos tocáveis e descrição de cada ferramenta.
- Cada ação abre uma sessão Termux própria com argumento fixo `--painel`, sem injetar comandos no terminal atual.
- Se o Manager já estiver aberto, use SESS, termine a operação e saia pelo menu 0. O painel não encerra operações nem ignora o bloqueio.
- Menus internos e confirmações continuam no terminal; conversão integral para interface gráfica e testes no aparelho permanecem pendentes.


- Base Android alpha.6, com Manager 1.0.142 atualizado para 1.0.158 e incorporado a partir de `manager/`.
- Inclui as melhorias 1.0.134–1.0.142: assistentes AWS, seletores Downloads, chave SSH e atualizações do portal com migrações de schema.
- Mantém SESS, tema azul, Fish opcional, indicador real de pkg/apt e assinatura privada.
- APK esperado: `0.118.0+uai.23`, versionCode `118023`. Identificador efetivo `com.termux`; `alsistemas.uaitermux` depende de bootstrap e pacotes recompilados.
- Não há APK pré-compilado. Build e runtime Android ainda precisam ser validados.
- Corrige falha por ausência de Secrets: chave privada temporária para testes, permanente com os quatro Secrets. Chaves temporárias diferentes exigem instalação limpa.

- Central SSH: troca de aparelho em dois códigos públicos e teste automático, acessível pelo menu S e pelos dois atualizadores.
- Teste em Android e servidor real ainda pendente.

- Central de atualizações por GitHub Releases, validação SHA-256, download de APK e Manager. Publicação de APK só com assinatura permanente; nenhuma desinstalação automática.

- Menu principal compacto; 5 Atualizações, S SSH, C menu clássico. Sem alteração dos fluxos de instalação ou das chaves.

- Central de servidores e projetos compacta, navegação local paginada e terminal SSH com validação do host.

- Renderizador compartilhado de menus internos em listas compactas, sem molduras nem truncamento de opções.
- Preferência persistida para restaurar a aparência clássica; descrições e ícones continuam configuráveis.
- Rótulos mais claros na central SSH, atualizações, configurações e diagnósticos.
- Entrada tolera espaços nas opções; mantém números, atalhos e confirmações originais.

- Central "Preciso de ajuda" (atalho H) para acesso, atualização, projetos, pacotes e relatórios.
- Diagnóstico SSH guiado, com mensagens distintas para autorização, rede, DNS, identidade do servidor, chave e permissões.
- Correção confirmada de permissões de arquivos privados locais; bloqueia links e chaves fora de ~/.ssh. Reutilização de chave existente sem copiar segredos.
- Recuperação orientada pela AWS quando o aparelho antigo não está disponível. Sem desativar validação de identidade, excluir chaves ou alterar o servidor automaticamente.
