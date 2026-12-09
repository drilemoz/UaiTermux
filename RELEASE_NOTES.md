# Uai Termux 0.1.0-alpha.21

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


- Base Android alpha.6, com Manager 1.0.142 atualizado para 1.0.156 e incorporado a partir de `manager/`.
- Inclui as melhorias 1.0.134–1.0.142: assistentes AWS, seletores Downloads, chave SSH e atualizações do portal com migrações de schema.
- Mantém SESS, tema azul, Fish opcional, indicador real de pkg/apt e assinatura privada.
- APK esperado: `0.118.0+uai.21`, versionCode `118021`. Identificador efetivo `com.termux`; `alsistemas.uaitermux` depende de bootstrap e pacotes recompilados.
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
