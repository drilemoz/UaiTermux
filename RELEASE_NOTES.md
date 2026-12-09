# Uai Termux 0.1.0-alpha.15

- Botão UAI na barra de teclas abre painel nativo Android com 11 atalhos tocáveis e descrição de cada ferramenta.
- Cada ação abre uma sessão Termux própria com argumento fixo `--painel`, sem injetar comandos no terminal atual.
- Se o Manager já estiver aberto, use SESS, termine a operação e saia pelo menu 0. O painel não encerra operações nem ignora o bloqueio.
- Menus internos e confirmações continuam no terminal; conversão integral para interface gráfica e testes no aparelho permanecem pendentes.


- Base Android alpha.6, com Manager 1.0.142 atualizado para 1.0.150 e incorporado a partir de `manager/`.
- Inclui as melhorias 1.0.134–1.0.142: assistentes AWS, seletores Downloads, chave SSH e atualizações do portal com migrações de schema.
- Mantém SESS, tema azul, Fish opcional, indicador real de pkg/apt e assinatura privada.
- APK esperado: `0.118.0+uai.15`, versionCode `118015`. Identificador efetivo `com.termux`; `alsistemas.uaitermux` depende de bootstrap e pacotes recompilados.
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
