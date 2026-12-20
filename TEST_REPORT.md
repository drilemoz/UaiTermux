# Validação alpha.30 — 2026-12-20

## Base e testes executados
- ZIPs alpha.29 e Manager 1.0.164: CRC, SOURCE_SHA256SUMS e igualdade do Manager independente conferidos antes de editar. 99 testes aprovados na base com o compilador do runtime.
- Alpha.30: 103 testes unittest aprovados; novos testes verificam consulta somente leitura com lock intacto, recusa de atualização pendente, janelas de página inteira, navegação e integração do callback. Inclui testes de Bash e Java isolados; a interface é verificada estaticamente.
- Ambiente não possui executável javac nem ct.sym: foi usado o compilador jdk.compiler do Java 21 via módulo, com -source 8 -target 8 no lugar de --release 8, sem alterar os testes entregues. Não equivale à verificação da API Java 8 por --release 8. GitHub Actions continua usando JDK 17 e seus testes originais.
- Teste Java do instalador com stubs Android e ZIP real anterior: atualização 1.0.164 → 1.0.165, verificação do conteúdo gerenciado, preservação de chave SSH fictícia, configuração, projeto, tema e módulo editado; ZIP malicioso/corrompido rejeitado.
- 156 arquivos Bash passaram em bash -n; 162 hashes do Manager validados. Sintaxe Java analisada no nível 8 em todas as 10 classes de integração e em TermuxActivity e TermuxTerminalSessionActivityClient após aplicação dos patches nos arquivos reais do commit upstream fixado; não foi feita resolução das classes Android.
- ZIPs finais conferidos por CRC, hashes e igualdade entre o Manager incorporado e independente. Nenhum arquivo da base removido, workflow e assinatura preservados.

## Limitações e comportamento
- Ainda não houve compilação completa do APK, instalação em Android 12–16 ou medição visual. A implementação reaproveita janelas nativas existentes, agora configuradas para página inteira; avisos e confirmações continuam diálogos modais. Tema acompanha o sistema. O retorno automático acontece quando uma sessão iniciada pelo painel conclui com exit 0 e permanece selecionada em primeiro plano; não troca após erro ou em segundo plano. A inicialização pelo launcher com sessão existente na conexão ao serviço usa a preferência de início gráfico; ao retomar a atividade já aberta, mantém a tela atual.
- Se o Manager clássico anterior estiver aberto, consultas de projetos continuam possíveis, mas ações que exigem o lock continuam solicitando sair pelo menu 0. O código não remove bloqueios, não mata sessões nem executa SSH automaticamente.
- Nenhuma alteração no GitHub ou AWS, nenhum segredo incluído. Compilar com os mesmos quatro Secrets permanentes, instalar por cima e testar no Moto G60. Validar fonte ampliada, rotação, navegação por gestos/botões, teclado, scroll, retorno gráfico e atualização sem perda de dados.

---

# Validação alpha.29 — 2026-12-09

- Base alpha.28: manifesto SHA-256 conferido, Manager independente 1.0.163 idêntico ao incorporado (163 arquivos), 97 testes locais aprovados antes das mudanças.
- Evidência do usuário: duas capturas de tela mostram Manager 1.0.163, cartões muito altos e botão Abrir terminal cortado. Não foi fornecido o log de compilação bem-sucedida da alpha.28.
- Alpha.29: 99 testes unittest aprovados, incluindo dois novos testes estáticos sobre dimensões, disposição dos cartões, área segura, rolagem e rodapé fixo. Não são testes de renderização Android.
- 156 scripts Bash passaram em bash -n; 162 hashes do Manager conferidos. Instalador Java com stubs e ZIP real 1.0.163 para 1.0.164: preservação de chave fictícia, configuração, projeto, tema e módulo editado aprovada.
- O APK precisa ser compilado no GitHub Actions e testado no aparelho, inclusive com navegação por botões/gestos, escala de fonte e rotação. Nenhuma alteração remota ou inclusão de Secrets.

---

# Validação alpha.28 — 2026-12-09

- Base alpha.27: 233 arquivos; Manager 1.0.162: 163 arquivos. CRC, SHA-256 e identidade dos Managers conferidos; 92 testes aprovados antes das alterações.
- Log GitHub Actions #5: 92 testes e instalador Java aprovados; falha na resolução de classpath do Gradle, 101 ocorrências de HTTP 429 em mensagens (46 URLs Maven Central distintas). Não chegou à compilação Java Android; nenhuma falha de assinatura demonstrada.
- Alpha.28: 97 testes unittest aprovados, incluindo 5 testes de retry/cache. Comando Gradle simulado: sucesso imediato, recuperação após 429, falha persistente após três tentativas, falha de compilação sem retry, integração com workflow. Esperas simuladas; não foi feito download real.
- 156 scripts Bash passaram em bash -n. 162 hashes do Manager verificados. Instalador Java com stubs e ZIP real 1.0.162 para 1.0.163: preservação da chave fictícia, configuração, projeto, tema e módulo editado aprovada.
- Cache Gradle e retries conservam repositórios oficiais, SDK, dependências e assinatura. Não há garantia contra limitação persistente do Maven Central; executar novo build no GitHub. Nenhuma mudança Android funcional, nenhum APK local e nenhuma alteração remota. Secrets não incluídos.

---

# Validação da entrega alpha.27 — 2026-12-09

## Base
- Alpha.26: 232 arquivos; Manager 1.0.161: 163 arquivos. CRC, manifesto SHA-256 da fonte, igualdade byte a byte dos dois Managers e 88 testes da base verificados antes das alterações.
- Nenhum arquivo anterior removido. Novo `tests/test_stability.py`. Identificador com.termux, versão-base upstream fixada, SDK 36 e configuração de assinatura permanente preservados.

## Testes executados
- `python -m unittest discover -s tests -q`: 92 testes aprovados, 4 novos. Java 8 em diretórios temporários: equivalência da listagem limitada com a clássica em mais de 1200 arquivos, exclusão de links/ocultos, interrupção de listagem; rejeição de lote acima de 10 mil itens e exclusão sobreposta sem mudanças; cancelamento durante a verificação SHA-256 e retomada de parcial completo sem rede. Teste de inicialização verifica uma única consulta de locales. Inspeção automatizada do bloqueio compartilhado e rolagem do download; esta última não é instrumentação Android.
- `python tests/test_java_bundle.py --previous-manager ../TermuxManager-v1.0.161.zip`: compilação do instalador Java com stubs Android; regressões do instalador, recuperação de arquivos ausentes, preservação do tema e perfil, rejeição de ZIP malicioso e corrompido. Atualização simulada com o Manager real 1.0.161 para 1.0.162, repetida para verificar idempotência, comparando todos os arquivos gerenciados não editados e preservando chave fictícia, preferências, projeto, tema e módulo editado.
- `python tools/validate_sources.py --manager manager`: 162 hashes, 68 fontes Bash do Manager. `bash -n` individual em 155 scripts de manager/ e tools/. CRC, manifestos e igualdade byte a byte do Manager independente verificados nos ZIPs finais.

## Limitações e decisões
- Sem Android SDK/Gradle, checkout upstream completo ou aparelho: não compilado o APK; compatibilidade Android 12 a 16, desempenho e layout em aparelho real não medidos. Nenhuma conexão ou publicação GitHub/AWS. Nenhuma garantia de atualização APK real até validar assinatura e instalação no dispositivo. O teste Java exercita a lógica do instalador, não o Android real.
- A listagem retém no máximo 1000 candidatos, mantém ordem/filtros e percorre o diretório; a pesquisa continua restrita aos itens exibidos. O fallback anterior permanece para API <26. Lotes gráficos passam a ter limite de 10 mil itens totais para restringir memória; operações ainda não são transações completas nem canceláveis. O cancelamento do download verifica o hash por blocos; rede ainda depende dos timeouts e não há serviço de segundo plano.
- O bloqueio é compartilhado dentro do processo Android para operações nativas, com checagem do lock existente antes da instalação; não substitui isolamento do sistema de arquivos contra processos externos. Nenhum benchmark quantitativo de velocidade, RAM ou bateria foi realizado.
- A terceira fase tem implementação local das seis etapas; antes de avançar para outra fase, prioridade para logs de compilação e testes em aparelho real.

---

## Histórico anterior (alpha.26)

# Validação da entrega alpha.26 — 2026-12-09

## Base e regressão
- ZIP alpha.25 (229 arquivos) e Manager 1.0.160 (162 arquivos): CRC, SOURCE_SHA256SUMS e igualdade do Manager independente conferidos. 82 testes da base aprovados antes das mudanças. Nenhum arquivo anterior removido; novos arquivos: UaiSettingsNative.java, settings_native.sh e test_settings_native_bridge.py.

## Testes realmente executados
- `python -m unittest discover -s tests -q`: 88 testes aprovados, incluindo seis novos. Leitura dos padrões sem escrever configuração, leitura de valores clássicos, alteração parcial, preservação de comentários e chaves desconhecidas, remoção de duplicatas apenas das chaves alteradas, leitura clássica do resultado, permissão 0600, rejeição de alterações inválidas e concorrentes, proteção contra lock, links e execução de dados de configuração. Teste Java 8 do parser e validador de campos extraídos da classe real, usando a saída da ponte Bash. Integração offline do novo Java com fixture, regressões anteriores aprovadas.
- `python tools/validate_sources.py --manager manager`: 162 hashes e 68 fontes Bash do Manager conferidos. `bash -n` individual em 155 scripts de manager/ e tools/.
- ZIPs finais verificados quanto ao CRC, manifestos, igualdade do Manager e preservação dos arquivos anteriores.

## Limitações
- Sem SDK Android/Gradle ou aparelho: não houve compilação completa, renderização, teste de SharedPreferences no Android ou atualização in-place real. Os testes da interface são verificações de código e lógica isolada, não instrumentação Android. Nenhum GitHub/AWS modificado.
- Preferências do Manager valem na próxima abertura; caminhos do Painel, projetos e backups permanecem protegidos, sem migração. A consulta ao Downloads verifica apenas o atalho usual; outros locais seguem detecção clássica. Endereço/usuário/porta/chave do servidor reutilizam o assistente SSH. Fish, atalhos, conta GitHub e manutenção avançada permanecem clássicos. Não existe novo editor de tema do terminal.
- A ponte usa o lock existente, valida chaves e revisões e grava somente campos alterados por renomeação no mesmo diretório. Protege contra sessões cooperativas, não contra escritores externos arbitrários. Preferência legada inválida exige correção pelo clássico. Arquivo acima de 64 KiB ou com link simbólico/hardlink é recusado. Encerramento forçado pode deixar arquivo temporário privado e lock para recuperação clássica. Nenhuma senha ou chave privada incorporada.
- Próxima etapa: alpha.27, otimização e estabilidade, priorizando logs de compilação recebidos.

---

## Histórico anterior (alpha.25)

# Validação da entrega alpha.25 — 2026-12-09

## Base e regressão
- ZIP alpha.24 (227 arquivos) e Manager 1.0.159 (162 arquivos): CRC e hashes conferidos; conteúdo do Manager independente igual byte a byte ao diretório manager/ do fonte. 80 testes da base aprovados antes de mudanças.
- Nenhum arquivo anterior removido. Acrescentados UaiFileOperations.java e test_file_operations.py; workflow, assinatura, identificador, SDK e rotas anteriores mantidos.

## Testes executados
- `python -m unittest discover -s tests -q`: 82 testes aprovados (80 herdados, dois novos). Testes Java 8 reais em diretórios temporários para seleção múltipla, cópia, movimento, renomeação, criação, exclusão, colisões, proteção das áreas do Manager, conteúdo oculto em pastas, recusa de links simbólicos, importação de ZIP válido, rejeição de traversal, nomes inválidos, ZIP corrompido, compartilhamento via cache. Testes de presença da interface e escopo do FileProvider; integração offline com fixture. Não equivalem a compilação/renderização Android.
- `python tools/validate_sources.py --manager manager`: 161 hashes conferidos. `bash -n` em 154 scripts.
- ZIPs de entrega conferidos quanto a CRC, manifestos, igualdade do Manager e preservação dos arquivos anteriores.

## Limitações
- Android SDK/Gradle e dispositivo indisponíveis: APK não compilado; não testado acesso real ao armazenamento, diálogos, compartilhamento Android ou instalação/atualização in-place. Nenhuma ação no GitHub/AWS.
- Importação utiliza Downloads acessível via Termux, não seletor SAF. Compartilhamento individual até 128 MiB, cache privado; ZIP até 1 GiB expandido, 10 mil entradas e 64 níveis. Seleção múltipla para copiar/mover/excluir; renomeação individual. Movimentos entre volumes dependem do suporte do sistema. Falhas em lotes podem deixar operações anteriores concluídas. Exclusão definitiva com confirmação; sem lixeira.
- Links simbólicos e áreas internas do Manager protegidos; pastas selecionadas incluem conteúdo oculto interno. Extração cria pasta nova, valida CRC/tamanho e não cria symlinks. Operações na thread de trabalho, bloqueio local e verificação inicial de lock do Manager, sem isolamento contra processos externos concorrentes ou serviço persistente. Encerramento forçado pode deixar pasta temporária oculta. Próxima fase: alpha.26, configuração gráfica, salvo logs de compilação prioritários.

---

## Histórico anterior (alpha.24)

# Validação da entrega alpha.24 — 2026-12-09

## Base e regressão
- ZIP alpha.23: 223 arquivos. Manager 1.0.158: 161 arquivos; CRC e hashes da base conferidos, conteúdo independente coincide byte a byte com `manager/` do fonte. 76 testes da base aprovados antes das mudanças.
- Nenhum arquivo anterior removido. Quatro arquivos novos: dois Java, uma ponte Bash e um teste. Assinatura, identificador, SDK 36, workflow, atualização gráfica e opções clássicas preservados.

## Testes realmente executados
- `python -m unittest discover -s tests -q`: 80 testes aprovados (76 herdados e quatro adicionais). Pareamento nativo em HOME temporários, transporte SSH e ssh-keygen simulados, autorização idempotente e backup das chaves autorizadas, rejeição de chave e host divergentes, endpoint alterado, nomes inválidos, tentativa de path traversal, lock, configuração e reparação local, recusa de links simbólicos, preservação de chave privada. A lógica remota herdada é exercitada localmente pelo fixture, não pela AWS.
- Compilação e execução Java 8 do parser de códigos públicos e impressão digital SHA-256, entradas inválidas e limites de porta; verificações de integração offline e da ponte gráfica (não são testes de renderização).
- `python tools/validate_sources.py --manager manager`: 161 hashes e 67 fontes Bash verificados; `bash -n` individual em 154 scripts Bash aprovado.
- `python tests/test_java_bundle.py`: testes do instalador com stubs, reparação, preservação de perfil e edições, controles de autostart, ZIP traversal e corrupção aprovados.
- ZIPs finais: CRC, arquivos, manifestos e coincidência byte a byte do Manager conferidos após empacotamento.

## Limitações e pendências
- Sem SDK Android, Gradle, checkout upstream completo ou aparelho: a interface Android nova ainda não foi compilada ou renderizada, e não houve teste de atualização real, de instalação de OpenSSH, clipboard/compartilhamento, SSH real, EC2 ou assinatura permanente.
- A ponte usa um processo não interativo em thread de trabalho, timeout de 120 s (600 s para OpenSSH), lock do Manager e protocolo público separado de mensagens. Se o Android encerrar o processo à força, pode ser necessário recuperar o lock pelo modo clássico e repetir/testar a mesma chave. Rotação/encerramento da Activity pode perder a tela de resultado; não existe serviço de execução em segundo plano.
- Chaves protegidas por senha e sessões que dependam de agente SSH podem precisar do terminal; recuperação AWS exige método de acesso autorizado. O assistente não ignora host keys nem envia chaves privadas. A configuração gráfica usa chaves em arquivos diretamente dentro de ~/.ssh, com nomes simples; caminhos especiais continuam no modo clássico.
- Nenhuma conexão real, publicação ou alteração foi feita no GitHub/AWS. Próxima etapa: alpha.25, operações gráficas de arquivos; corrigir primeiro logs recebidos.

---

## Histórico anterior (alpha.23)

# Validação da entrega alpha.23 — 2026-12-09

## Base e regressão
- ZIP alpha.22 (219 arquivos) e Manager 1.0.157 (161 arquivos): CRC íntegro, conteúdo do Manager coincidente byte a byte, hashes SOURCE_SHA256SUMS conferidos.
- 73 testes herdados passaram antes das alterações. Nenhum arquivo da base removido.

## Testes executados
- `python -m unittest discover -s tests -q`: 76 testes aprovados (73 herdados, 3 novos, mais verificações do manifesto Android no teste de integração). Inclui compilação Java pura da transferência e metadados e execução de respostas HTTP simuladas: retomada 206, reinício 200, resposta truncada, Content-Range inválido, hash divergente, cancelamento prévio, host inválido, total desconhecido e reutilização de arquivo verificado.
- Handoff Bash do Manager: arquivo privado, hash válido, argumento inválido, downgrade e corrupção. A instalação real não foi disparada pelo teste.
- `python tools/validate_sources.py --manager manager`: 160 entradas do manifesto verificadas, 66 fontes Bash.
- `bash -n`: 153 scripts aprovados.
- Integração Android offline em fixture: provider não exportado, autoridade isolada, permissão de leitura temporária e recurso XML de escopo restrito; versão, bundle, assinatura de build e rotas herdadas preservados.

## Limitações e pendências
- Sem SDK Android/Gradle ou aparelho disponível: não foi compilado APK, nem testado o FileProvider, instalador Android, assinatura real, renderização, permissão de instalação ou transferências reais do GitHub.
- Download é vinculado ao diálogo; fechar/cancelar preserva o parcial, sem serviço em segundo plano. O cancelamento é cooperativo, com timeout de conexão/leitura de 10 s; durante leitura/hash pode não ser instantâneo. Retomada depende de HTTP Range. Arquivos privados permanecem para reutilização; limpeza automática não implementada.
- Manager 1.0.158 usa confirmação transacional existente no terminal (sem digitar comandos), com backup e lock. Versões anteriores usam fluxo clássico. A preservação de dados reais e assinatura permanente depende de validação em aparelho e configuração de assinatura no GitHub.
- Nenhuma alteração remota em GitHub ou AWS, nenhuma credencial incluída. Próxima etapa: alpha.24, assistente SSH gráfico, priorizando erros de compilação recebidos.

---

## Histórico anterior (alpha.22)

# Validação da entrega alpha.22 — 2026-12-09

## Base recebida
- ZIP fonte alpha.21: 216 entradas, CRC íntegro.
- ZIP Manager 1.0.156: 161 entradas, CRC íntegro; os 161 arquivos coincidem byte a byte com `manager/` do fonte.
- 160 hashes SHA-256 do manifesto anterior conferidos.
- 67 testes da versão anterior passaram antes das alterações.
- Nenhum arquivo da base foi removido. Módulos operacionais, assinatura, workflow, instalador de dados e identidade `com.termux` preservados.

## Comandos executados na alpha.22
- `python -m unittest discover -s tests -v`: 73 testes aprovados, incluindo 6 novas verificações de cobertura das rotas, abertura inicial, fallback, prevenção de dupla integração, layout e retorno da central de atualizações.
- `python tools/validate_sources.py --manager manager`: 160 hashes e 66 fontes Bash do Manager validados.
- `bash -n` individual sobre todos os 153 scripts Bash de `manager/` e `tools/`: sem falhas.
- `python tests/test_java_bundle.py`: compilação Java com stubs e testes do instalador aprovados (preservação de perfil, cores e edições; reparação; controle de autostart; ZIP traversal; arquivo não listado; hash corrompido). Aviso do javac sobre source/target Java 8, sem falha.

## Limites
- Testes da interface nativa são verificações offline do código e integração com fixture; não são testes de renderização Android.
- A integração foi conferida contra os pontos de entrada e APIs do commit upstream fixado em STATUS.json. O checkout completo e Android SDK/Gradle não estavam disponíveis localmente.
- A abertura normal usa `env` e `login` do Termux com uma variável de ambiente limitada à primeira sessão. Ausência de binários, preferência desativada, modo failsafe ou bloqueio ativo preservam o caminho clássico. Validar comportamento real de login, shell Fish/Bash, primeira instalação, telas pequenas, acessibilidade, rotação, retorno à atividade e sessões em andamento no Android.
- Testar instalação e atualização in-place com mesma assinatura em Android 12–16, preservação de chaves SSH e dados reais, e build/publicação via GitHub Actions. Nenhum APK foi produzido localmente.
- Não foram feitas alterações na AWS ou no GitHub. Não foram incluídas credenciais.

## Próxima etapa
Alpha.23: downloads gráficos com progresso real e cancelamento, integridade, atualização do Manager e instalação do APK. Corrigir primeiro qualquer log de compilação recebido.
