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

# Uai Termux | 0.1.0-alpha.27

## Alpha.27 — Otimização e estabilidade

- Uai Termux 0.1.0-alpha.27, Manager 1.0.162, BUILD_NUMBER=27, versionCode 118027, SDK 36.
- Listagem de arquivos com memória limitada a 1000 candidatos, preservando ordem e filtros; leitura tradicional para Android anterior à API 26. Limite de 10 mil itens por operação múltipla, incluindo subpastas; rejeita seleção de exclusão repetida/sobreposta antes de alterar dados.
- Início gráfico evita criar ícones e textos desnecessários, reduz altura dos cartões compactos; download usa conteúdo rolável e verificação SHA-256 cancelável, preservando o parcial. Janela inicial acessada somente após exibição.
- Bloqueio compartilhado no processo Android para arquivos, SSH e configurações; instalação do APK verifica operações nativas e lock do Manager antes de abrir instalador. Não é lock de sistema para escritores externos.
- Manager consulta lista de locales uma única vez; GitHub Actions confere manifesto de origem e sintaxe Bash completa antes da integração. SDK, identificador, upstream e assinatura permanente mantidos.
- Sem migração de dados ou remoção de funcionalidades. Compilação completa e testes reais Android 12–16 pendentes; testes locais descritos em TEST_REPORT.md.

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


## Central gráfica de servidores (alpha.17)

- Central gráfica para Iguatama Online e AL Sistemas, com seis botões em cada serviço: verificar funcionamento, atualizar, testar SSH, configurar acesso, abrir terminal e opções avançadas.
- Rotas diretas fixas reutilizam os fluxos existentes, incluindo confirmação de atualização e verificação obrigatória da identidade SSH. Nenhuma conexão ou alteração remota ao abrir o painel.
- Managers anteriores a 1.0.152 abrem os menus anteriores. A interface continua usando sessões independentes e o bloqueio de operações.


## Central gráfica de atualizações (alpha.16)

- Central gráfica de atualizações pelo botão UAI: versões instaladas, consulta HTTPS assíncrona das Releases, estados de disponibilidade e botões separados para APK e Manager.
- A consulta é somente leitura, valida o formato dos metadados e limita a resposta. Downloads e confirmação continuam nos instaladores existentes, que consultam novamente e verificam SHA-256. ZIP e histórico permanecem acessíveis.
- Se o Manager local não oferecer as novas rotas, o painel abre a central de texto anterior. Nenhuma sessão ativa é encerrada.

## Painel gráfico Android (alpha.15)

- Botão UAI na barra de teclas abre painel nativo Android com 11 atalhos tocáveis e descrição de cada ferramenta.
- Cada ação abre uma sessão Termux própria com argumento fixo `--painel`, sem injetar comandos no terminal atual.
- Se o Manager já estiver aberto, use SESS, termine a operação e saia pelo menu 0. O painel não encerra operações nem ignora o bloqueio.
- Menus internos e confirmações continuam no terminal; conversão integral para interface gráfica e testes no aparelho permanecem pendentes.

## Ajuda guiada e recuperação

- Central "Preciso de ajuda" (atalho H) para acesso, atualização, projetos, pacotes e relatórios.
- Diagnóstico SSH guiado, com mensagens distintas para autorização, rede, DNS, identidade do servidor, chave e permissões.
- Correção confirmada de permissões de arquivos privados locais; bloqueia links e chaves fora de ~/.ssh. Reutilização de chave existente sem copiar segredos.
- Recuperação orientada pela AWS quando o aparelho antigo não está disponível. Sem desativar validação de identidade, excluir chaves ou alterar o servidor automaticamente.

Projeto Android para gerar, pelo GitHub Actions, um APK privado do **Termux** com **TermuxManager 1.0.163** incorporado, nome de aplicativo **Uai Termux**, ícone azul de terminal + engrenagem e aparência padrão **PowerShell clássico**.

## Menus internos (alpha.13)

Menus unificados usam listas compactas sem molduras, preservando rótulos completos, números, atalhos e preferências de ícones/descrições. Configurações > Aparência > 4 alterna entre menus compactos e molduras antigas; o menu clássico inicial continua disponível. Confirmações e telas de progresso não foram modificadas.

## Atualizações (desde alpha.10)

Menu 5: consulta Releases, instala o Manager ou baixa o APK para Downloads. O Android confirma a atualização; nunca desinstale o app para atualizar. A abertura automática depende da permissão de compartilhamento existente; caso contrário, abra o APK em Arquivos. ZIP e main ficam em Outras formas de atualizar. Verificação na abertura apenas avisa sobre publicações novas.

O workflow publica uma Release marcada como latest após testes e compilação, somente com os quatro Secrets de assinatura permanente configurados. Para instalar sem perder dados, a assinatura precisa corresponder à instalação anterior. Sem eles, apenas Artifacts de teste. Configure KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD com a mesma chave já usada no aparelho. Cada build exige versão nova; não sobrescreve tags existentes. A distribuição automática pressupõe repositório público. O SHA-256 verifica integridade do download, não substitui a assinatura Android.

## Central de servidores e projetos (alpha.12)

Menu 1: os dois serviços compartilham a mesma chave SSH; o estado mostrado é apenas local. Teste a conexão ou abra o terminal explicitamente. Menu 2: projetos locais com oito por página, B importar, R restaurar, L limpar, P/N navegar. Atalhos antigos A/I mantidos na lista.

## Novo menu principal (alpha.11)

Sete opções compactas: servidores, projetos, execução, arquivos, atualizações, ferramentas e configurações. [?] Ajuda, [H] Preciso de ajuda, [S] SSH e [C] menu clássico. Sem contagem de processos a cada retorno. As operações avançadas continuam nos módulos existentes.

## Identidade e versão

- **Nome visível no Android:** Uai Termux, inclusive traduções locais que declararem `application_name`.
- **Package ID:** `com.termux` (mantido obrigatoriamente para compatibilidade com o bootstrap e caminhos Linux).
- **Versão da integração:** `0.1.0-alpha.28` / `BUILD_NUMBER=28`.
- **Manager incorporado:** código editável em `manager/`, originado da versão 1.0.142 fornecida, atualizado para 1.0.163; 162 arquivos validados no manifesto.
- **Termux base:** `termux/termux-app` no commit `8629e632fcb95da272221be327db653fb24befe9`, com `versionName` upstream `0.118.0` e `versionCode` upstream `118`, verificados no código.
- **APK versionName:** `0.118.0+uai.28`; **versionCode:** `118028` (calculado na integração). Atualização in-place exige também mesma assinatura e package ID.

O código Android upstream é obtido pelo workflow no commit fixo. O componente Manager está em `manager/`; a integração valida o manifesto e incorpora seus arquivos no APK. Não existe segundo aplicativo nem snapshot duplicado.

## Migração de identidade — pendência explícita

Identificador solicitado: `alsistemas.uaitermux`. O APK desta entrega conserva `com.termux` para poder usar o bootstrap oficial. Os executáveis nativos têm caminhos absolutos compilados para `/data/data/com.termux/files/usr`; mudar apenas o manifesto/Gradle produz um APK que não funciona corretamente. A perda de dados não resolve essa dependência.

Para concluir a migração, é necessário gerar bootstraps por arquitetura para o novo prefixo, manter um repositório de pacotes compatíveis (incluindo dependências), adaptar constantes, manifestos e scripts upstream e testar instalação limpa, apt/pkg, shell e execução de projetos. Referências: [Termux](https://github.com/termux/termux-app) e [build de bootstraps](https://github.com/termux/termux-packages/wiki/For-maintainers). Não foi realizada uma substituição cosmética de applicationId. Os namespaces Java upstream permanecem inalterados.

Repositório adotado para o atualizador: `drilemoz/UaiTermux`, branch `main`, com manifesto e código dentro de `manager/`. Publique o ZIP nesse repositório ou ajuste as URLs se o nome real for diferente. O acesso online depende da visibilidade/autorização do repositório; em repositório privado sem credenciais, o atualizador GitHub do shell não funcionará. Atualização do APK continua por nova compilação e instalação assinada.

## Visual padrão

- Fundo do terminal: azul `#012456` (PowerShell clássico).
- Texto: `#CCCCCC`; cursor branco `#FFFFFF`.
- Tema aplicado ao arquivo `~/.termux/colors.properties`, **somente quando ele ainda não existe**, durante a inicialização do Termux depois do bootstrap, sem alterar a configuração de quem já personalizou o terminal.
- Ícone: arte original com prompt `>_` e engrenagem (`integration/branding/source-icon.png` como fonte), empacotada nos `mipmap-*` (`mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi`), ícones redondos e adaptativos.
- Para voltar ao visual de origem, altere ou exclua `~/.termux/colors.properties` e abra nova sessão/recarregue o terminal. Em uma instalação existente com tema personalizado, **o tema azul não sobrescreve as cores já definidas**.

## Barra de teclas, Fish e progresso do apt

- **Novo botão SESS** ao final da primeira fileira de teclas extras (ESC, HOME etc.). Um toque abre ou fecha a gaveta nativa com as sessões abertas do Termux, sem exigir gesto da borda esquerda; na gaveta continuam disponíveis seleção, criação e gerenciamento de sessões. A ação nativa `DRAWER` é reutilizada, sem scripts, permissões nem comandos de shell extras.
- O atalho é acrescentado em memória à barra atual, inclusive se `extra-keys` estiver personalizado, sem reescrever `~/.termux/termux.properties`. Caso a configuração já tenha um `DRAWER`, não cria botão duplicado. A primeira fileira terá uma tecla a mais e poderá ficar mais compacta em telas estreitas; requer teste visual no dispositivo.

- A barra de teclas extras do Android acompanha a cor azul `#012456`, por substituição controlada de um único recurso `activity_termux.xml` de um commit fixo. O teclado virtual do Android (SwiftKey/Gboard) não é modificado.
- O Manager 1.0.163 oferece Fish, sugestões e `chsh`. Em uma **nova configuração inicial**, pergunta uma única vez, com resposta padrão Sim, se o Fish deve se tornar padrão; em atualizações de instalações já concluídas, não muda o shell automaticamente.
- Instalações `pkg`/`apt` exibem **painel TUI do terminal** com atividade/log em tempo real e indicador indeterminado, sem estimativa fictícia. Se houver escolha de mirror ou prompt de dpkg, o terminal interativo recebe controle. **Não é uma janela nativa Android**; isso exige integração separada entre Java e processos Bash e testes no aparelho.
- Fish e progresso real já estão aplicados ao código canônico em `manager/`; o integrador verifica sua presença.


## Recursos do Manager 1.0.163

- **Central de execução**: serviços MariaDB e phpMyAdmin locais e execução de projetos PHP/Node, com diagnóstico de portas e processos.
- **[T] Iniciar tudo**: inicia apenas serviços previamente instalados e o projeto escolhido; em ambientes com vários projetos, pede a seleção e guarda preferência. Não instala dependências nem inicializa todos os projetos automaticamente.
- **Importação de projetos**: navegador de arquivos e tratamento de conflitos; evita importar Downloads/Home inteiros por acidente, aplica exclusões previstas.
- **phpMyAdmin**: instalação controlada mediante confirmação, vinculado ao endereço local, não altera bancos existentes sem autorização.
- Os recursos são próprios da versão 1.0.163 do script e ainda exigem validação de runtime no Android.

## Instalação do Manager embutido

- Primeira instalação: após concluir o bootstrap, verifica o bundle e instala em `~/scripts/manager`; cria atalhos `manager` e `mm` em `$PREFIX/bin` e acrescenta um bloco de autoinicialização a `~/.bash_profile`.
- Prefixo já existente: executa a verificação em uma thread antes de liberar a sessão do terminal, resolvendo o caso em que o bootstrap não era repetido.
- Reparo: apenas em pastas **gerenciadas por essa integração**, identificadas por `.termux-manager-bundle-installed`, os arquivos faltantes são restaurados, sem substituir os existentes. Instalações preexistentes ou modificadas sem marcador são preservadas.
- Proteções: caminhos canônicos, rejeição de entradas ZIP desconhecidas/duplicadas, limite de tamanho e entradas, hash SHA-256 de **cada arquivo** confrontado com índice separado integrado ao APK, origem validada pelo MANIFEST.json e pacote contendo somente arquivos declarados.
- Atualizações do APK **atualizam arquivos gerenciados não modificados do Manager**; a atualização de versões gerenciadas anteriores para 1.0.163 é feita somente para arquivos gerenciados com hash conhecido, preservando customizações e instalações externas. Instalações não gerenciadas devem utilizar a atualização própria do Manager após backup.
- Um erro no componente opcional do Manager não apaga o `$PREFIX` do Termux.

Desativar autoinicialização do menu (`manager` e `mm` continuam disponíveis):

```bash
touch ~/.termux-manager-no-autostart
```

Reativar:

```bash
rm -f ~/.termux-manager-no-autostart
```

O atalho `manager-autostart` oferece também `manager-autostart status`, `manager-autostart disable`, `manager-autostart enable` e `manager-autostart remove`, que remove apenas o bloco delimitado da `.bash_profile` preservando o restante. Use `remove` se não quiser mais nenhuma alteração de inicialização automática; a versão atual não fornece um comando para recriar esse bloco sem nova execução do instalador.

## Compilar no GitHub Actions

1. Crie ou atualize um repositório GitHub de preferência **privado**, mantendo os arquivos e a pasta `.github/workflows` na raiz.
2. **Para atualizações entre versões, configure a assinatura privada permanente** com os quatro Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD`. O arquivo do keystore deve conter a chave privada e ser representado em Base64 numa única linha (JKS ou PKCS12). Não envie keystore ou Secrets ao repositório nem inclua nos ZIPs públicos.
3. Execute **Actions → Gerar Uai Termux APK → Run workflow** ou publique uma alteração na branch `main`.
4. O workflow fixa o commit do Termux e confere o snapshot do Manager, prepara Android SDK 36/NDK 29, valida Python/Java/Bash, integra, compila `:app:assembleDebug`, verifica a assinatura usando `apksigner` e disponibiliza **Uai-Termux-APK-build-N** nos Artifacts em caso de sucesso.
5. Caso falhe, consulte o log e o Artifact **Uai-Termux-DIAGNOSTICO-build-N**. Sem nenhum dos quatro Secrets, o workflow gera uma chave privada temporária, exclusiva daquela execução, e produz um APK de teste. Se apenas alguns Secrets estiverem configurados, ou o keystore for inválido, o build falha com diagnóstico. Nunca é usada a chave pública `testkey_untrusted.jks`. O modo de assinatura consta em `signing.txt` no Artifact.

Uma chave própria pode ser criada num ambiente protegido usando `keytool` (Java JDK), por exemplo:

```bash
keytool -genkeypair -keystore TermuxManager-privada.p12 -storetype PKCS12 \
  -alias termux-manager -keyalg RSA -keysize 3072 -validity 10000
base64 -w 0 TermuxManager-privada.p12 > keystore-base64.txt
```

Informe as senhas e alias reais apenas no GitHub Secrets. No **GitHub Manager** use **Repositório → Secrets → Importar** para importar um arquivo `.env` UTF-8 com os quatro valores, caso prefira, mas não guarde esse arquivo no GitHub. Salve um backup confiável da keystore: se perdê-la, os próximos APKs não atualizarão os anteriores. O workflow usa `assembleDebug` com chave privada permanente (quatro Secrets) ou temporária (nenhum Secret), nunca uma assinatura Debug pública. A chave temporária é removida após a compilação e não é publicada. Cada execução sem Secrets usa uma nova chave: para instalar outro APK de teste, será necessário desinstalar a versão de assinatura diferente, perdendo os dados locais. Para evitar isso, configure os quatro Secrets desde a primeira instalação que pretende manter.

## Segurança na instalação

**Importante: o aplicativo continua com o package ID `com.termux`.** APKs de assinatura diferente não substituem o Termux instalado. Antes de qualquer desinstalação, faça backup externo verificável de `$HOME`, `$PREFIX` e dos arquivos de projetos. Complementos Termux:API, Termux:Boot, Termux:Widget etc. podem exigir assinaturas compatíveis e devem ser testados antes de uso.

Pacotes Linux extras instalados pelo Manager ainda podem exigir internet; incorporar os scripts não incorpora todos os pacotes de distribuição.

## Testes e limitações

```bash
python3 -m unittest discover -s tests -p 'test_*.py' -v
python3 tests/test_java_bundle.py
```

Esses testes verificam integração transacional, hashes, preservação de dados, proteção contra entradas maliciosas, reparo e cores usando fixtures e Android stubs. **Não representam um build Gradle/Android real nem testes num telefone físico.** O APK somente será validado após GitHub Actions completar a compilação e depois de testes em aparelho.

## Fontes e licenças

- Termux: https://github.com/termux/termux-app (GPLv3)
- TermuxManager: https://github.com/drilemoz/UaiTermux

O ícone desta integração é arte original. Para redistribuição do APK, observe as obrigações de licença do Termux e de outras dependências.

## Central SSH — troca de celular

1. Nos dois aparelhos, abra `manager` e escolha **S — Central SSH**.
2. No novo, escolha **1 — Configurar este celular**. Confirme a geração local de chave (sem senha para compatibilidade com atualizações não interativas), ou reaproveite a existente. Copie o código `UAI-PEDIDO1`.
3. No antigo (já autorizado e com identidade SSH do servidor conhecida), escolha **3 — Autorizar outro celular**, cole o pedido, informe um nome e confirme. Envie o código `UAI-OK1` de volta por uma conversa confiável.
4. No novo, escolha **2 — Recebi a autorização**, cole o retorno e confirme a origem. O assistente testa a chave e a identidade do servidor antes de salvar a conexão compartilhada.

Não copie chaves privadas; o retorno contém somente dados públicos. Se o aparelho antigo não estiver acessível, use um acesso autorizado de recuperação da AWS ou uma chave privada previamente protegida. A opção 5 mantém a configuração manual. O fluxo automático usa ED25519, OpenSSH e servidor Linux com `authorized_keys`, `flock` e chave de host ED25519 padrão. Chaves existentes com senha exigem agente SSH para os atualizadores. Identidades divergentes em known_hosts não são substituídas. A cópia automática depende de Termux:API; sem ela, copie a linha exibida. Não há QR Code, revogação de chaves ou backup de chave privada nesta versão.
