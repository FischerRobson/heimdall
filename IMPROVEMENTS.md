# Melhorias — Heimdall

Estado do projeto após a revisão de código de outubro/2026 e plano das próximas etapas. Os itens concluídos ficam registrados com o commit correspondente; o restante está em ordem de prioridade.

> Build, testes (60) e demo validados rodando em 27/10/2026 — ver `TESTING.md`.

---

## 1. Concluído nesta revisão

### Bugs corrigidos — `Fix bugs found in code review`

| Prioridade | Bug | Onde |
|---|---|---|
| Alta | Waterfall de traces posicionava spans com `startTime % duration` (barras em posições aleatórias) | `TracePage.tsx` |
| Alta | Traces do próprio Heimdall lotavam o registro — o filtro por path nunca batia | `TraceFilter.java` |
| Alta | `NumberFormatException` em locale com vírgula decimal (pt_BR) ao calcular % do heap | `MetricsService.java` |
| Alta | Detecção do RabbitMQ via JMX sempre vazia (`ClassCastException` engolida) | `RabbitMQConnection.java` |
| Alta | `/traces/method/{method}` lia `@QueryParam` → NPE → 500 | `TraceResource.java` |
| Média | Span ficava na pilha quando o método lançava `Error`; exceção sem mensagem não marcava erro | `HeimdallInterceptor.java` |
| Média | Chamada à API de management do RabbitMQ sem timeout (travava `/connections`) | `RabbitMQConnection.java` |
| Média | Docker: sem reconexão, stats sequenciais (N × segundos), callback não fechado, `/docker/host` inexistente | `DockerService.java`, `DockerResource.java` |
| Média | Health check `@Liveness` falhava no startup (Kubernetes reiniciaria o pod) | `HeimdallHealthCheck.java` |
| Média | Pool Agroal (o que o Quarkus usa) não era detectado — só HikariCP | `AgroalConnection.java` (novo) |
| Baixa | Cabeçalho com uptime parado e "live" fixo | `App.tsx` |
| Baixa | Página Docker sem auto-refresh | `DockerPage.tsx` |
| Baixa | NPE com `e.getMessage()` nulo em `Map.of` | Hikari/Kafka |
| Baixa | Beans com mesmo nome simples viravam um nó só | `BeansService.java`, `BeansPage.tsx` |
| Baixa | `heimdall-docker` não era opcional de fato | `heimdall-core/pom.xml` |

**Correção ao levantamento anterior:** o `findAny()` em `MetricsBroadcaster` **não era bug** — `connection.broadcast()` já envia para todas as conexões do endpoint, então várias abas recebem updates.

### Rotas — `Prefix Heimdall routes in @Path instead of quarkus.rest.path`

`quarkus.rest.path=/heimdall/api/` era global e moveria todos os endpoints da aplicação hospedeira. Agora cada resource do Heimdall declara o prefixo no próprio `@Path`.

### Funcionalidades — `Add heap dumps, thread dump history, exports and lazy-loaded pages`

- Heap dump pela UI (`GET /heimdall/api/metrics/heapdump`)
- Histórico de thread dumps (últimos 10) com comparação entre dois dumps
- Exportação: métricas (CSV/JSON), traces (JSON), thread dump (JSON / texto estilo jstack)
- Botões de copiar em stack traces, bodies e erros de span
- Code-splitting das páginas com `React.lazy`

### Testes e CI — `Add first test suite and GitHub Actions CI`

Primeira suíte (`heimdall-core/src/test`) cobrindo API, interceptor, `TraceContext`, `MetricsService`, Agroal, histórico de thread dumps e heap dump. CI no GitHub Actions com `mvnw verify` + build do frontend.

### Rumo ao MVP (usável como dependência)

- `Move all packages under com.fischer.heimdall` — pacotes genéricos (`metrics`, `health`, `utils`…) podiam colidir com classes da aplicação hospedeira; o prefixo também passou a excluir os beans do Heimdall do grafo.
- `Make heimdall-core a well-behaved library` — sem Camel/OpenAPI, sem `application.properties` no jar, `heimdall-docker` com `beans.xml` próprio e sem dependência do core nele.
- `Package the dashboard inside the heimdall-core jar` — `frontend-maven-plugin` + `base: '/heimdall/'`; o jar agora serve a UI em `/heimdall/`.
- `Add heimdall-demo` — app de exemplo que usa o Heimdall como dependência; vira o ambiente de desenvolvimento.

### Primeira release — `v0.1.0`

- Build, testes e demo validados de ponta a ponta. Rodando de verdade, apareceram e foram corrigidos dois bugs: requests com exceção não tratada (500) não geravam trace, e `/heimdall` sem barra dava 404.
- `.github/workflows/release.yml`: uma tag `vX.Y.Z` publica no GitHub Packages e cria um GitHub Release com os jars. A `v0.1.0` foi publicada em 27/10/2026.
- `TESTING.md`: guia de build, demo, uso em outro projeto e publicação.

### Manutenção dos workflows

`actions/checkout`, `actions/setup-java` e `actions/setup-node` atualizadas de `@v4` para `@v5` em `ci.yml` e `release.yml` (as v4 rodavam em Node 20, depreciado nos runners). Node do build e do CI: 20 → 24 (o 20 saiu de suporte em abril/2026).

### Cobertura de testes do backend

- 30 → 60 testes; cobertura de linhas 58% → 87% (branches 42% → 69%), medida com `quarkus-jacoco`.
- Detectores Kafka/Hikari/Redis/RabbitMQ testados com MBeans falsos no MBeanServer (`FakeMBeans`) e, no RabbitMQ, a API de management servida por um HTTP server local.
- Captura de traces: bodies e headers/cookies sensíveis mascarados, `Heimdall.tag()`, `/traces/errors`, limite do registro; endpoints de métricas (histórico, GC, heap dump) e readiness.
- Bugs encontrados pelos testes e corrigidos:
  - **Hikari** — o detector procurava a chave `name` no ObjectName, mas o Hikari registra `com.zaxxer.hikari:type=Pool (<nome>)`: NPE e `/connections` respondia 500 em qualquer app com Hikari e `register-mbeans=true`. O máximo agora vem do bean `PoolConfig` (`MaximumPoolSize`); antes `MaxConnections` não existia e o uso ficava sempre 0%.
  - **Kafka** — os beans por tópico/partição batem na mesma query e sobrescreviam os totais do cliente, dependendo da ordem.
  - **RabbitMQ** — o JSON inteiro da API (`rawJson`) não vai mais para os stats exibidos na UI.

### Estatísticas por método (Fase 2)

- `MethodStatsRegistry`: chamadas, erros, tempo médio/mín/máx, última chamada e último erro por `classe#método`, com contadores atômicos.
- O interceptor coleta em **toda** chamada de um bean `@HeimdallMonitor` da aplicação, com ou sem trace HTTP ativo (scheduler e mensageria entram). O filtro de classes internas ficou em cache por classe (`ClassValue`).
- `GET/DELETE /heimdall/api/beans/stats`; limiar de lento em `heimdall.monitor.slow-threshold` (padrão 500 ms).
- Página beans: nós coloridos por saúde (alternável com cor por escopo), chamadas e tempo médio no nó, tabela por método no painel e botão `clear stats`.
- Validado no demo: `slowReport` ~503 ms aparece como lento; `fail` e o 404 de `get` como erro.

### Levantamento de 16/12/2026 — Fase 0 (base)

Primeira fase do plano de execução dos itens P8–P13 e "Qualidade e projeto".
- Gerador de carga no `heimdall-demo` (`LoadGenerator`, ligado com `%dev.demo.load.enabled=true`): chama os endpoints de pedidos por HTTP a cada segundo, com leituras rápidas, relatórios lentos, 404, 400 e 500. O repositório do demo passou a guardar no máximo 200 pedidos.
- UI: a página atual fica no hash da URL (`/heimdall/#/trace`), o que permite deep-link e mantém a página no reload; navegação agrupada (overview, jvm, app, infra).
- Componentes compartilhados `LoadingState`, `EmptyState` e `ErrorState` (`components/PageState.tsx`) e anel de `:focus-visible` (itens do P2).
- `CHANGELOG.md`; o `release.yml` usa a seção da tag como corpo do GitHub Release (com fallback para as notas geradas).
- `.github/dependabot.yml` para Maven, npm e GitHub Actions, com minor/patch agrupados.

### Levantamento de 16/12/2026 — Fase 1 (segurança, P4)

- **Desligado em prod por padrão:** `HeimdallSettings` resolve `heimdall.enabled` uma vez (sem valor: liga em dev/test, desliga em prod) e é a única fonte usada pelo guard, `TraceFilter`, interceptor e coletor.
- **Token opcional** (`heimdall.auth.token`): o `HeimdallGuard` exige `Authorization: Bearer` ou o cookie `heimdall_session` em `/heimdall/api/*` e `/heimdall/ws/*`; os arquivos do dashboard continuam públicos para mostrar o login. O cookie é um HMAC do token (não o token), HttpOnly e SameSite=Strict. `AuthResource` faz login, logout e status, com limite de 20 falhas por minuto. Aviso no log quando roda em prod sem token.
- **Flags por recurso** (`heimdall.features.*`: `heap-dump`, `capture-bodies`, `capture-headers`): as sensíveis ficam desligadas em prod quando não configuradas. `GET /heimdall/api/features` informa a UI, que esconde o botão de heap dump; o endpoint responde 403 com a flag desligada.
- UI: tela de login (`AuthGate`), que também reaparece quando o WebSocket cai por falta de sessão.
- Testes: `HeimdallSettingsTest` (perfis e padrões), `HeimdallAuthTest` (token, cookie, WebSocket, logout) e `FeatureFlagsTest`. 146 testes no core.
- Desvio do plano: em vez de migrar tudo para um `@ConfigMapping`, as configurações novas ficaram num bean `HeimdallSettings`; as `@ConfigProperty` de tamanhos e limites continuam onde estão (os testes unitários as ajustam diretamente).

### Levantamento de 16/12/2026 — Fase 2 (rede de segurança no CI)

- **Matriz de compatibilidade** no CI: Quarkus 3.20.6, 3.27.6, 3.33.5 e 3.34.5 × Java 21 e 25 (só `verify` das bibliotecas). Para builds com Quarkus antes do 3.31, o artefato de teste agora é configurável (`quarkus-junit.artifact`, que antes era `quarkus-junit5`). Os builds com 3.20.6 e 3.27.6 foram validados localmente.
- **E2E com Playwright** (`heimdall-ui/e2e/`): um job sobe o jar do demo como em prod (com token e gerador de carga) e roda testes de login, API sem sessão, navegação por hash e um smoke test por página. Ainda não rodou localmente: no WSL faltam bibliotecas do Chromium (`sudo npx playwright install-deps chromium`). O primeiro run no CI é a validação.
- **Vitest** para `toCsv`, `timestampedName`, `diffDumps` e `toJstackText` (extraídos para `pages/threads/dumpUtils.ts`); `npm test` roda no CI.

### Levantamento de 16/12/2026 — Fase 3 (percentis, P8)

- `stats/LatencyHistogram`: buckets fixos em escala log (0,1 ms × 1,15^i, 98 buckets, ~800 bytes), sem lock; o percentil é o limite superior do bucket, limitado ao máximo visto (no máximo 15% acima do real). `stats/RateWindow`: 60 slots de 1 s para req/s e taxa de erro do último minuto.
- **Por endpoint** (`endpoints/`): a chave é método + template da rota (`RouteTemplates` monta a partir dos `@Path` da classe e do método, sem regex: `{id: \d+}` → `{id}`). O registro é feito no fim da resposta (`TraceFilter.complete`), então os 500 não tratados entram. 5xx conta como erro; 4xx é contado à parte. `GET/DELETE /heimdall/api/endpoints/stats`. Os traces ganharam o campo `route`.
- **Por método**: p50/p95/p99, chamadas/s e taxa de erro do último minuto. A saúde passou a seguir a taxa recente (`heimdall.monitor.error-rate-threshold`, padrão 5%), e `WebApplicationException` 4xx não conta como erro (resolve o débito da seção 4).
- UI: página **Endpoints** (tabela ordenável, barra de p95; clicar abre os traces filtrados via `#/trace?endpoint=...`); coluna p95 na tabela por método da página Beans.
- Validado no demo sob carga: `GET /orders/report` com p50 ≈ 667 ms e p95 ≈ 871 ms (atraso simulado de 400–900 ms), 404 contados como 4xx, `/orders/fail` com 100% de erro, `OrderService.get` (que lança `NotFoundException`) sem erros.

### Levantamento de 16/12/2026 — Fase 4 (métricas da JVM, P9)

- Snapshot (`Metrics`) ganhou: `memoryPools` (non-heap, metaspace, cada pool, buffers direct/mapped), `processInfo` (classes, file descriptors), `containerLimits` (`ContainerLimitsReader`: cgroup v2 com o caminho de `/proc/self/cgroup`, fallback v1, cache de 1 min; tudo null fora de container com limite), `topThreads` (`ThreadCpuSampler`: delta de `getThreadCpuTime` sobre o tempo de parede desde a amostra anterior, top 10) e `gcActivity` (coletas, maior e total do último minuto + taxa de alocação via `getTotalThreadAllocatedBytes`).
- `GcEventListener`: escuta as notificações de GC (registrado no startup, removido no shutdown), guarda as últimas 200 com coletor, ação, causa, duração e heap antes/depois. `GET /heimdall/api/metrics/gc/events`.
- Débito corrigido: `getThreadInfo(ids, 0)` em lote, reaproveitado pela contagem de estados e pelo top de CPU.
- UI: página **Memory** (pools com barra usado/committed/max, buffers, limites do container, timeline das coletas com a tabela das últimas 12), card "Off-heap & process" no dashboard, abas Off-heap / Allocation / GC time no gráfico (e no CSV), tabela "Top CPU threads" ao vivo na página de threads.
- Validado no demo: pools e buffers aparecem, `System.gc()` gera um evento "end of major GC" com heap 21 → 12 MB, top threads mostra as threads do event loop e do compilador. 194 testes no core.
- Observação: no WSL não há limite de cgroup, então o card de container mostra "no cgroup limits"; os limites foram testados com árvores falsas de cgroup v1/v2.

### Levantamento de 16/12/2026 — Fase 5 (histórico estendido, P10)

- `MinuteAggregator` (dentro do `MetricsHistory`): cada coleta também entra num acumulador do minuto corrente, que fecha na virada do minuto num `AggregatedSnapshot` com média e máximo por série (memory, nonheap, cpu, processCpu, threads, alloc, pause) e o tempo de GC gasto no minuto (do contador acumulado). Guarda `heimdall.history.long-limit` minutos (padrão 60); o minuto em andamento vem por último.
- `GET /heimdall/api/metrics/history?range=1h` (sem parâmetro, ou `3m`, continua devolvendo os snapshots crus).
- UI: seletor 3m / 1h no gráfico; no 1h a área é a média e a linha tracejada é o máximo do minuto, atualizado a cada 15 s.
- Validado no demo: 20 amostras por minuto (coleta de 3 s) e o minuto corrente parcial no fim.

### Levantamento de 16/12/2026 — Fase 6 (filtros de tracing, parte do P3)

- `heimdall.tracing.exclude-paths`: globs (`*` dentro de um segmento, `**` entre segmentos, `?` um caractere; `/static/**` também casa `/static`), compilados uma vez em `PathPatterns`. O `TraceFilter` não cria trace para esses paths, mas registra a request nas stats por endpoint (`countOnly`).
- Página de traces: filtro "> X ms" e chips 2xx/3xx/4xx/5xx, combináveis com a busca, os filtros antigos e o filtro por endpoint; o export respeita todos.
- Testes: `PathPatternsTest` e `ExcludePathsTest` (perfil com exclusões: sem trace, mas contado).

### Fase 22 — Heimdall Desktop (PLANO.md)

- **Standalone sem alvo**:
  - `heimdall.standalone.target` virou opcional. Sem ele, a fonte fica "no JVM chosen" e a UI abre na página **JVMs**;
  - `POST /heimdall/api/standalone/jvms` (admin) troca o alvo, mas **só para pids locais** listados pelo Attach API, e nunca o próprio processo. Host ou URL JMX só vêm da configuração: escolher pela API deixaria um chamador fazer o processo conectar em qualquer lugar, e o cliente JMX desserializa o que o servidor manda.
- **MBean `com.fischer.heimdall:type=Dashboard`** (core):
  - registrado no startup quando o Heimdall está ligado, com url, versão e se é protegido; `StandardMBean`, porque a classe registrada não segue o nome da interface;
  - `/heimdall/api/source` de uma fonte remota traz o `dashboardUrl` quando o alvo roda Heimdall, e a página JVMs oferece o dashboard completo dele.
- **`heimdall-desktop`** (Electron, fora do Maven):
  - `main.js` sobe o standalone com o java do runtime embutido, em `127.0.0.1`, numa porta livre e com um token aleatório por execução, e faz o login na sessão da janela;
  - links que não são dashboards locais abrem no navegador; janela com sandbox e contextIsolation;
  - `scripts/prepare-resources.mjs` monta o runtime com `jdeps` mais os módulos que só aparecem por nome (attach, JMX RMI, JNDI RMI, JFR, crypto). O resultado tem 18 módulos e 135 MB;
  - helpers testados com `node --test` (6 testes, sem Electron).
- **Release**: o job `desktop` em matriz (Ubuntu, Windows, macOS) gera AppImage/deb, exe (NSIS) e dmg, anexados à release; no dry run, sobem como artefato. **Sem assinatura** por enquanto. No CI, os helpers rodam num job próprio. Dependabot passou a cobrir o npm do desktop.
- **Validado localmente**:
  - o standalone no runtime do jlink, sem alvo, lista o demo, anexa por pid (métricas do alvo), recusa um host (400) e mostra o `dashboardUrl` do demo;
  - a UI é servida.
  - O Electron em si não foi executado aqui (WSL, sem display); o build dos instaladores roda no CI.
- **Pendente**:
  - assinatura (Apple Developer ID e notarização; certificado Authenticode);
  - auto-update;
  - e2e da página JVMs: ela só aparece no standalone, e o e2e roda o demo. A cobertura vem dos testes de API do `StandaloneTest`.

### Fase 21 — Multi-instância (hub) e `heimdall-kubernetes` (PLANO.md)

- **Hub no core** (`com.fischer.heimdall.hub`):
  - `InstanceProvider` é plugável; `ConfiguredInstances` lê `heimdall.hub.instances` (`nome=url`, só http/https, barra final removida) com `heimdall.hub.token`;
  - `HubService` consulta em paralelo `metrics`, `endpoints/stats`, `alerts` e `health` de cada instância, com timeout de 3 s, sem seguir redirects e com cache de 2 s, e monta o `InstanceSummary` (heap, CPU, threads, uptime, versão, req/s, pior p95 e endpoint, 5xx%, alertas disparando);
  - status `up`, `unauthorized` (401/403) ou `down`;
  - não há proxy genérico de caminhos, então não há SSRF além dessas leituras fixas.
- **`heimdall-kubernetes`**:
  - `KubernetesService` é um `InstanceProvider`: pods por `heimdall.kubernetes.selector`, `Running` e com IP viram instâncias em `scheme://ip:port` (IPv6 entre colchetes), com namespace e node nos labels e cache de 10 s;
  - sem selector, só o próprio pod (`HOSTNAME`);
  - `/heimdall/api/kubernetes/pods` traz fase, node, IP, restarts, e por container requests e limits, estado, a última terminação (`OOMKilled (exit 137)`) e os probes legíveis, além dos 10 eventos mais recentes do pod (listados no namespace e filtrados no cliente; sem permissão para eventos, a lista vem vazia);
  - fora do cluster, `available:false` com o erro.
- **Achado**: os campos de `@ConfigProperty` de um bean lidos por outro bean vêm nulos, porque o acesso passa pelo client proxy. `KubernetesSettings` ganhou accessors.
- **UI**:
  - página Instances (aparece com hub ativo) com a tabela comparativa e o pior valor de cada coluna destacado;
  - seletor no header que abre o dashboard da instância;
  - página Kubernetes (aparece com o módulo) com cards por pod;
  - helpers `dashboardUrl` e `worstIndex` com Vitest.
- **Testes**:
  - `HubTest`: o app vigia a si mesmo, um endereço morto e entradas inválidas;
  - `KubernetesModuleTest`, com o mock server (`@WithKubernetesTestServer` e o `KubernetesClient` injetado, para funcionar em toda a matriz): pods, limites, OOMKilled, probe, evento, e o hub alimentado pelo Kubernetes lendo os "pods" (o próprio app) como `up`;
  - e2e da página Instances, com o hub apontando para o próprio demo no CI.
- **Validado no demo**: `self` up com números reais e `ghost` down.
- **Pendente**: WebSocket e dados ao vivo da instância selecionada dentro do hub. Por ora, o seletor abre o dashboard dela.

### Fase 20 — Fonte de dados remota e `heimdall-standalone` (PLANO.md)

- **`JvmSource`** (`com.fischer.heimdall.jvm`): `local()`, `name()`, `connection()`, `mxBean`/`mxBeans` e atalhos (memory, threads como `com.sun.management.ThreadMXBean`, runtime, os, unixOs, classLoading, GCs, pools, buffers, hotspot).
  - `LocalJvmSource` é o `@DefaultBean`, sem proxies; `JvmSources.LOCAL` cobre testes que constroem serviços na mão.
  - Passaram a usá-lo: `MetricsService` (incluindo pid e `java.version` do alvo, este lido uma vez por processo), `ThreadCpuSampler`, `ThreadDumpService`, `AlertService` (deadlock), `IncidentResource`, `DiagnosticsService`/`DiagnosticCommands` (`invoke` pela conexão, ou seja, histograma, flags e NMT funcionam remotamente), `GcEventListener` (notificações registradas pela conexão por `ObjectName`, com `start()`/`stop()` públicos para religar) e `HeapDumpService`.
  - Os detectores de conexão continuam locais (dependem de CDI). Os limites de cgroup só valem para o JVM local.
- **Agente presente ou não**:
  - `/features` ganhou `agent`; com `agent=false`, heap-dump, jfr, logs, log-levels, config, scheduler-control e cache-control saem como off;
  - `dumpThreads` (virtual threads) e o heap dump recusam no modo remoto, porque o arquivo ficaria na máquina do alvo;
  - `GET /heimdall/api/source` informa local, nome, `connected`, erro, pid e VM.
- **`MetricsCollector`**: uma falha ao ler a JVM vira um WARN único e um INFO quando volta, em vez de exceção a cada tick.
- **`heimdall-standalone`**: um app (uber-jar na porta 9090, não publicado no Central) com `RemoteJvmSource`.
  - O alvo pode ser um pid (Attach API: `startLocalManagementAgent`, com nome de exibição pelo `VirtualMachine.list`), `host:port` ou uma URL `service:jmx:`. Credenciais são opcionais.
  - Proxies em cache, com heartbeat de 5 s: ao perder a conexão, larga os proxies, reconecta e religa as notificações de GC.
  - `GET /heimdall/api/standalone/jvms` lista as JVMs locais.
  - A JMX por RMI pede `quarkus.naming.enable-jndi=true`, que o Quarkus desliga por padrão.
- **UI**: as páginas que precisam do agente ficam escondidas (`AGENT_PAGES`), há um badge "remote · nome" (ou "unreachable") e o bloco de virtual threads é escondido.
- **Validação**: um teste (`StandaloneTest`) expõe a própria JVM de teste por JMX/RMI numa porta livre e confere source, métricas, dump, flags e features. No demo, por pid real: pid, pools e eventos de GC vindos do demo, dump com 51 threads, virtual threads 501, heap dump 403; ao matar o demo, `connected:false` e um aviso só.
- **Pendente**:
  - o uber-jar do standalone ainda não é anexado ao GitHub Release;
  - JFR remoto (`FlightRecorderMXBean`) fica para depois.

### Fase 19 — Extensão Quarkus, Dev UI e nativo (PLANO.md)

- **`heimdall-quarkus`** (runtime) e **`heimdall-quarkus-deployment`**:
  - o runtime depende do `heimdall-core`, que continua publicado e funcionando sozinho como artefato de compatibilidade;
  - o descritor vem do `quarkus-extension-maven-plugin`, e o `quarkus-extension.yaml` traz os metadados;
  - `HeimdallRecorder` entrega ao core o que o build calculou.
- **Build steps** (`HeimdallProcessor`):
  - feature `heimdall`;
  - templates de rota a partir do Jandex (`@Path` de classe e método, interfaces e implementadores), com chave `classe#método(tipos)` no formato de `Class.getTypeName`. O `RouteTemplates.preset` vem antes da reflexão, que fica como fallback;
  - grafo de beans a partir do `ValidationPhaseBuildItem` (resolução do próprio Arc), sem beans sintéticos de framework e com nomes legíveis para classes geradas;
  - `heimdall.tracing.include` lido no build: um `AnnotationsTransformer` adiciona `@HeimdallMonitor` às classes que batem. Antes, o `include` só valia para classes que já tinham a anotação, porque o interceptor só se liga a elas;
  - card no Dev UI com Dashboard, "Endpoints: N" e "Beans: N". Com `doNotEmbed`, o Dev UI troca o label pelo ícone de link, por isso a contagem vai no título;
  - nativo: `ReflectiveClassBuildItem` para as classes `com.fischer.heimdall.*` do índice, e `version.properties` como recurso.
- **Correção**: `ClassMatcher.glob` agora faz `**.` casar com zero pacotes. Antes, `com.acme.**.*Handler` não pegava `com.acme.PriceHandler`.
- **`heimdall-quarkus-it`** (não publicado): uma app com `PriceHandler` (só incluído via `include`) e `StockService` (que não é span).
  - `ExtensionTest` cobre a feature, a UI, os templates, o `include` e o grafo do build;
  - `BuildTimeDataTest` (só JVM) confirma o preset;
  - `NativeExtensionIT` roda o mesmo contra o binário com `-Pnative`.
- **Demo** passou a usar `heimdall-quarkus`. Validado: features listam `heimdall`, grafo e rotas vêm do build, o dashboard responde, e o card aparece no Dev UI em dev mode, com as três páginas.
- **CI**: os três módulos entram na matriz, os dois publicáveis no release, e há um job `native` com `graalvm/setup-graalvm`.
- **Pendente**: a imagem nativa não foi construída localmente, porque a máquina não tem `gcc` nem Docker (o `native-image` falha no toolchain check). A validação fica com o job de CI. A demo inteira em nativo (docker-java, H2, Hibernate) não foi tentada.

### Fase 18 — Integração com `quarkus-security` (PLANO.md)

- **Configuração**:
  - `heimdall.auth.mode` aceita `token` (padrão) ou `quarkus-security`; outro valor falha no start;
  - `heimdall.auth.roles.admin` e `.read` aceitam listas separadas por vírgula, com padrões `heimdall-admin` e `heimdall-read`;
  - nesse modo os tokens são ignorados, com aviso no start.
- **Guard**:
  - roda antes da autenticação do Quarkus (ordem `MIN_VALUE`), por isso chama ele mesmo o `HttpAuthenticator` da aplicação e repassa a identidade com `QuarkusHttpUser.setIdentity`;
  - o request fica pausado durante o `Uni` e é retomado no contexto Vert.x original, para o corpo de um PUT ou POST não se perder (há teste para isso);
  - sem identidade: 401 "Sign in to the application first"; identidade sem papel Heimdall: 403;
  - o ator da auditoria é o nome do usuário.
- **`/auth/status`**: informa `mode`, `user` e `role`. O `/auth/login` responde 409 nesse modo.
- **Falha fechada**: sem mecanismo de autenticação na aplicação (`HttpAuthenticator` não resolvível), o start loga um erro e a API responde 500. Validado no demo, que não tem segurança.
- **UI**: no `AuthGate`, uma tela "sign in to the application", ou "signed in as X, without a Heimdall role", no lugar do formulário de token. O evento de não autorizado agora reconsulta o status.
- **Testes**: `ApplicationSecurityTest`, com um `HttpAuthenticationMechanism` de teste que lê o header `X-Test-User` e `quarkus-security` em escopo de teste. Cobre anônimo, token ignorado, mapeamento de papéis, 403 sem papel, status, auditoria com usuário, login 409 e corpo preservado.
- **Pendente**: validação com OIDC ou basic de verdade num app. O demo segue no modo token.

### Fase 17 — Módulo `heimdall-health` (PLANO.md)

- **Módulo novo `heimdall-health`**, com o pacote `com.fischer.heimdall.appchecks` e a rota `/heimdall/api/checks`. O `/heimdall/api/health` do core é a saúde do próprio Heimdall, e um `HealthResource` no mesmo pacote colidia com o do core. Já está no CI, na matriz, no release e no RELEASING.
- **`HealthMonitor`**:
  - lê `SmallRyeHealthReporter` (liveness, readiness, startup, wellness) a cada `heimdall.health.interval` (10s), ou na hora com `?refresh=true`, que continua GET para o papel de leitura poder usar;
  - guarda o estado e há quanto tempo está assim, e um histórico de 200 mudanças. Um check que some vira `GONE`, e o primeiro UP de um check não é notícia;
  - os dados do check passam pelo mesmo mascaramento da página de config, por nome e por URL com senha.
- **Alertas plugáveis**: o core ganhou `AlertSource`, que um módulo implementa para alimentar uma regra, e a regra `HEALTH_DOWN` (`health-down`, limiar 0, imediata). O `AlertService` lê as fontes a cada coleta.
- **Página Checks**: só aparece com o módulo. Tem cards por check e a tabela de mudanças; o tipo de evento `health` ganhou cor no gráfico.
- **Demo**: o check "warehouse" fica DOWN 20 s a cada 2 min quando o gerador de carga está ligado, e o Agroal já traz o próprio check. Validado no demo: DOWN, histórico, evento e alerta `health-down` disparando.
- **Testes:** `HealthModuleTest` (tipos, dados mascarados, mudança, evento, leituras e alerta) e e2e da página.

### Fase 16 — Módulo `heimdall-hibernate` (PLANO.md)

- **Módulo novo `heimdall-hibernate`**, no mesmo padrão do `heimdall-cache`. Já está no CI, na matriz de compatibilidade, no `release.yml` e no RELEASING.
- **Captura do SQL**:
  - `HeimdallStatementInspector` (`@PersistenceUnitExtension`) recebe o SQL quando o Hibernate prepara o statement;
  - `SqlTimingListener` (via `hibernate.session.events.auto`, definido no `microprofile-config.properties` do módulo) mede cada execução JDBC;
  - os dois se ligam por um `ThreadLocal` no `SqlRecorder`.
  - O Quarkus avisa no start que a propriedade é "unsupported". O aviso é esperado e está documentado; um valor vazio, para desligar, quebra a validação de config.
- **SQL normalizado** (`SqlNormalizer`): strings e números viram `?`, listas de IN colapsam, espaços se juntam e o texto é cortado em 2000 chars. Os valores nunca aparecem. São no máximo 500 statements distintos.
- **N+1** (`NPlusOneDetector`): o core ganhou `TraceListener`, chamado ao fechar o trace e antes da amostragem.
  - A mesma select normalizada repetida ≥ `heimdall.hibernate.n-plus-one-threshold` (5) vezes vira `trace.warnings`.
  - Vira também um grupo `kind: warning` no `ErrorRegistry` (`recordWarning`), por endpoint + SQL.
  - Traces com aviso sempre passam pela amostragem.
- **Página Database**: só aparece quando `/api/database` responde. Mostra os cards do `Statistics` do Hibernate e as abas most time, slowest e most frequent, com limpeza para admin.
- **Erros e traces**: a página de erros marca os avisos em âmbar, e o detalhe do trace lista os avisos e ganha uma cor para spans `sql`.
- **Demo**:
  - catálogo em H2 (`Product`/`Category`), com `/catalog` (join) e `/catalog/slow` (N+1 proposital), ambos no gerador de carga;
  - a geração de schema usa `schema-management.strategy`; os testes do módulo ficam na chave antiga, por causa do Quarkus 3.20 da matriz.
- **Observação**: o Quarkus liga batch fetching por padrão, então uma associação lazy num loop vira uma query com IN, e não um N+1. Os exemplos usam uma query por item.
- **Testes:**
  - `HibernateModuleTest`: span com tempo, N+1 no trace e como aviso, literal não vaza, números da página;
  - `SqlNormalizerTest`;
  - e2e da página Database.

### Fase 15 — Tracing mais profundo (PLANO.md)

- **Amostragem** (`TraceSampler`): decidida no fim do trace. Ficam sempre os 5xx, os traces com span em erro e os mais lentos que `heimdall.monitor.slow-threshold`; dos outros, fica a fração `sample-rate`. Stats e erros contam tudo.
- **Limite de memória**: `TraceRegistry` ganhou `heimdall.traces.max-size` (16M), com o tamanho estimado por `HeimdallTrace.estimatedBytes()`. O trace mais novo sempre fica, mesmo que sozinho passe do limite.
- **Inclusão de classes**: `heimdall.tracing.include` com `ClassMatcher`, que aceita globs (`**` atravessa pacotes, `*` fica dentro de um segmento) e `@anotação`; o resultado é cacheado por classe.
- **Trace id W3C**: vem do OTel quando há span válido, senão do `traceparent` de entrada (validado: zeros e versão `ff` recusados), senão é gerado. O `parentSpanId` também é guardado. O `OtelBridge` usa reflexão; a API do OTel já vem pelo Micrometer, então "presente" significa SDK no classpath.
- **Chamadas de saída** (`OutgoingCallFilter`, um `@Provider` de cliente JAX-RS que o REST Client do Quarkus aplica a todos os clientes):
  - o span guarda destino, método, path, status e tempo; a query string nunca é guardada;
  - o span entra no trace sem ir para a pilha, então chamadas feitas durante a espera não viram filhas dele;
  - o `traceparent` é enviado, a menos que o OTel esteja ativo e faça isso.
- **UI**: trace id no detalhe, com link quando `otel-link` está configurado; cor própria para spans `http-client`; aviso de amostragem.
- **Demo**: `ShippingClient`/`ShippingResource` (o demo chama a si mesmo) e `/orders/{id}/shipping` no gerador de carga.
- **Testes:**
  - `OutgoingCallTest` (REST Client real em escopo de teste: span, `traceparent` propagado com o span id registrado, trace do outro lado com o mesmo id, query string fora, `traceparent` inválido ignorado);
  - `SamplingTest` (rate 0: sucessos fora, 500 dentro, stats completos, `/traces/settings`);
  - `TracingRulesTest` (sampler, `traceparent`, `include`, limite de bytes);
  - Vitest de `traceLink`.

### Fase 14 — Tempo real unificado e estados de UI (PLANO.md)

- **Socket**: `live/LiveSocket` em `/heimdall/ws/live`.
  - O cliente manda `{"subscribe": [...]}`, e cada mensagem substitui o conjunto anterior. Para cada canal novo, o `LiveHub` envia o estado atual com `initial: true`; depois, só as atualizações.
  - Os dados só são calculados quando alguém assinou o canal. Cada payload é serializado uma vez por envio, e todo envio é fire-and-forget.
- **Fontes**:
  - a cada coleta: métricas, endpoints e beans;
  - só quando mudam: alertas (assinatura de ids e status) e erros (`ErrorRegistry.version()`);
  - traces e eventos: por cursor (`TraceRegistry.cursor()/since()`, `EventLog.cursor()/after()`), em lote a cada 1 s, com até 50 traces por envio.
  - Os registros não conhecem o hub, então não há dependência circular.
- **UI**:
  - `LiveClient` (puro, testável com socket falso) mantém a assinatura igual aos canais com listener e, ao reconectar, pede tudo de novo;
  - `LiveProvider`/`useLiveChannel`/`useLiveStatus`; o `useLiveMetrics` passou a usar o canal `metrics`.
  - Trace, Endpoints, Beans, Errors, o badge de alertas e os marcadores do gráfico pararam de fazer polling. Os que dependem de leitura ativa (Connections, Docker, Scheduler, Cache, Profiling, App metrics, Memory/GC events, Audit) continuam com polling.
- **Banner global** "connection to the application lost — reconnecting…".
- **Estados de tela**: `LoadingState`/`EmptyState`/`ErrorState` em Trace (que antes engolia o erro), Connections, Docker e Threads; Beans e Dashboard já tinham no `App`.
- `/heimdall/ws/metrics` mantido por compatibilidade.
- **Validado no demo** com um cliente WebSocket cru: em 12 s, chegaram os estados iniciais, 4 updates de endpoints, 10 lotes de traces e 1 de alertas, e nada de canais não assinados.
- **Testes:** `LiveSocketTest` (estado inicial e updates, erros só quando mudam, traces e eventos em lote, canais não assinados não chegam, canal desconhecido ignorado), `TraceRegistryTest.since…`, Vitest do `LiveClient` (assinatura, roteamento, reconexão) e um e2e que confere que há um único socket.

### Fase 13 — Acesso e auditoria (PLANO.md)

- **Papéis** (`security/Role`): `heimdall.auth.token` dá admin; `heimdall.auth.read-token` dá leitura.
  - A sessão guarda o papel. Os dois tokens são comparados sempre, em tempo constante.
  - Sem nenhum token configurado, todo mundo é admin, como antes.
  - Só `read-token` configurado: tudo fica somente leitura, com WARN no startup. Tokens iguais também geram WARN.
- **Guard**: o papel vai para o `RoutingContext`.
  - "Ação" é qualquer método que não seja GET/HEAD/OPTIONS em `/heimdall/api/`, exceto `/auth/`. Também contam como ação quatro leituras: heap dump, download do `.jfr`, `/audit` e `/incident`.
  - Uma sessão de leitura recebe 403 nas ações. Como o caminho é o canônico, `;x` não contorna a regra (há teste).
- **Auditoria** (`AuditLog`, anel de 500, também no log `heimdall.audit`):
  - registra ações, login/logout e tentativas recusadas, com o status final;
  - quem: `session <4 bytes do SHA-256 do id>`, `bearer token` ou `anonymous`, mais o endereço e o papel.
- **`/features`** devolve `admin`; para uma sessão de leitura, as features de ação aparecem como `false`. A UI usa isso para esconder os botões (GC, capturas de thread dump, limpar stats/erros/histórico de alertas, download do dump completo) e mostra o badge "read-only".
- **Pacote de incidente** (`incident/IncidentResource`): zip em streaming com summary, métricas de 3 min e 1 h, thread dump, traces, endpoints, métodos, erros, alertas, eventos e VM. Logs e config só entram quando as flags permitem. Cada parte é independente: se uma falhar, vira `.error.txt`.
- **UI**: link "incident bundle" no cabeçalho para admins e aba **audit** em Runtime.
- **Vazamento corrigido** (o `IncidentApiTest` pegou): o `LogCapture` guardava mensagem e stack trace crus, então `password=hunter2` numa exceção aparecia na página de logs e no zip. Agora os dois passam por `maskInline` (`RuntimeApiTest.capturedLogsAreMasked`).
- **Validado no demo** com os dois tokens:
  - leitura: GET 200, POST gc 403, incident 403;
  - admin: 200 nos dois;
  - zip com as 13 partes e sem o segredo `hunter2`;
  - as linhas `heimdall.audit` saem no log.
- **Testes:**
  - `ReadTokenTest`: leitura × ação, auditoria por papel, sessão de leitura, features, login auditado sem o id;
  - `GuardPathsTest.actionsAreWritesAndAFewReads`;
  - `IncidentApiTest`: as partes do zip e nenhum segredo nele;
  - e2e: incidente e auditoria.

### Fase 12 — Alertas (PLANO.md)

- `alerts/`:
  - `AlertRule` (9 regras);
  - `AlertEngine`: máquina de estados pura, sem relógio nem CDI. Fluxo ok → pendente → disparado → resolvido. Histerese: resolve em 90% do limiar. Um sujeito que some (endpoint sem tráfego, pool removido) resolve com "no longer reported". Histórico de 100.
  - `AlertService`: avalia cada coleta do `MetricsCollector` sem nunca lançar.
  - `AlertNotifier`: webhook JSON ou Slack via `java.net.http`, numa thread própria; 3 retries (2 s / 10 s / 30 s) só para erro de rede, 429 e 5xx; fila de até 100; a URL nunca vai para o log, só o host.
- **p95 por janela**: o histograma do endpoint é cumulativo, então o `LatencyHistogram` ganhou `counts()` e `percentileBetween`, que fazem a diferença entre o snapshot de cerca de 1 min atrás e o atual.
- **Mínimos e frequência**: p95 e taxa de 5xx exigem 10 chamadas no minuto; pools e Kafka são lidos a cada 30 s, porque passam por MBeans ou por sonda TCP.
- UI:
  - badge "N alerts firing" no cabeçalho;
  - página **Alerts** com ativos, histórico, regras e o botão "notify me" (Notification API, guardado em `localStorage`).
  - **Sem push pelo WebSocket nesta fase**: a UI faz polling de 5 s. O push fica com o WebSocket unificado da Fase 14.
- Validado no demo:
  - com `endpoint-p95.threshold=100`, `GET /orders/report` disparou e a mensagem Slack chegou ao receptor local;
  - `/orders/fail` fica abaixo de 10 chamadas por minuto e não alerta, como esperado.
- Testes: `AlertEngineTest`, `AlertNotifierTest` (servidor HTTP local: JSON, escape no Slack, retry em 500, sem retry em 404, URL não-http recusada), `AlertsApiTest` (perfil com limiar baixo), `LatencyHistogramTest`; Vitest de `newlyFiring`; e2e da página.

### Fase 11 — Erros e eventos (PLANO.md)

- `errors/ErrorRegistry`: agrupa por tipo + primeiro frame da aplicação (pula JDK, Quarkus, Vert.x, Hibernate, proxies CDI...).
  - Três fontes: `HeimdallInterceptor` (métodos monitorados, sem 4xx de `WebApplicationException`), `TraceFilter` (5xx: `routingContext.failure()`, ou um grupo `HTTP 500 @ rota` quando nada lançou) e um handler no logger raiz para ERROR com throwable (instalado sempre que o Heimdall está ligado, independente da flag `logs`).
  - A mesma exceção vista pelas três conta uma vez (mapa fraco por identidade).
  - Até 200 grupos (sai o menos recente), 20 trace ids por grupo, stack de 40 frames, mensagem mascarada com `maskInline`.
- `events/EventLog` (anel de 500) com `GET /heimdall/api/events?since=`: startup com versão da aplicação, pausa de GC ≥ 250 ms, erro novo, nível de log alterado/restaurado, job pausado/retomado, cache invalidado.
- UI: página **Errors** (nav "app"), com filtro, detalhe com stack e o botão que abre a página de traces filtrada pelos ids (`#/trace?ids=`). Marcadores como linhas verticais no gráfico do dashboard, com a legenda dos últimos 4 embaixo.
- Observação: um `IllegalArgumentException` que a aplicação mapeia para 400 ainda conta como erro do método (como na página Beans); só `WebApplicationException` 4xx é ignorada.
- Testes: `ErrorsApiTest` (agrupamento e deduplicação, log, 500 sem exceção, 4xx ignorado, evento de erro novo, frames de framework), `EventsApiTest`; Vitest de `markers.ts` e `ago.ts`; e2e da página Errors.

### Fase 10 — Diagnóstico da JVM (PLANO.md)

- `diagnostics/`: comandos de diagnóstico da JVM (os do `jcmd`) pelo MBean `DiagnosticCommand`.
  - **Histograma de classes** (`GC.class_histogram`, com ou sem full GC, top 500 por bytes, uma captura por vez, flag `heap-histogram`).
  - **Flags** (`VM.flags`) + coletores + linha de comando mascarada (só com a flag `config`).
  - **NMT** (`VM.native_memory summary`).
- **Dump completo de threads** (`HotSpotDiagnosticMXBean.dumpThreads`, JSON), que enxerga virtual threads: resumo por executor, agrupamento por stack igual e download do JSON. No JDK 21 o JSON não marca a thread virtual; ela é reconhecida pelo frame `VirtualThread.run` no fundo da stack (a primeira heurística, por container, contava threads de pool como virtuais — pego na validação com o demo).
- UI: página **Diagnostics** (histograma com Δ entre capturas, "só o que cresceu" e CSV; flags com as de dimensionamento primeiro; barras de NMT) e seção de virtual threads na página Threads.
- Débitos: memória do Docker desconta `inactive_file`/`total_inactive_file` (`DockerMemoryTest`); o link de heap dump abre em aba nova sem `download`, então um erro aparece como JSON em vez de virar um `.hprof` falso. A versão "fixa" do `HealthResource` já tinha sido resolvida (`HeimdallVersion`).
- Testes: `DiagnosticsParsingTest`, `DiagnosticsApiTest` (histograma, flags, NMT, 20 virtual threads agrupadas, download), `FeatureFlagsTest`; Vitest de `histogram.ts` e `format.ts`.

### Publicação no Maven Central (16/12/2026)

- Coordenadas novas `io.github.fischerrobson:heimdall-*` (o Central exige um namespace verificado; `com.fischer` pediria o domínio `fischer.com`). Os pacotes Java continuam `com.fischer.heimdall.*`. Saiu o GitHub Packages, que exigia token até para baixar.
- `LICENSE` (Apache-2.0) e metadados exigidos pelo Central no pom pai (descrição, url, licença, developers, scm, issues), sem o Maven acrescentar o artifactId aos links dos módulos.
- Profile `release`: jar de javadoc (`doclint` desligado por causa do Lombok), assinatura GPG sem prompt (`MAVEN_GPG_PASSPHRASE`) e `central-publishing-maven-plugin` com `autoPublish` e espera até publicar. `-Dheimdall.release.dry-run=true` faz tudo menos o upload.
- `release.yml`: tag `vX.Y.Z` → confere formato, se a tag está na `master` e se o CHANGELOG tem a seção (uma versão no Central é permanente) → build, testes, assinatura, publicação → GitHub Release. Rodado à mão vira ensaio (nada é enviado), com os jars como artefato.
- Ensaiado localmente: bundle com os 3 módulos + pom pai (jar, sources, javadoc, pom), 13 assinaturas válidas com uma chave descartável, demo fora. Passo a passo e configuração inicial no `RELEASING.md`.
- **Falta (do lado do dono do repositório):** criar a conta no Central Portal, gerar o token e a chave GPG, cadastrar os 4 secrets e rodar o ensaio.

### Revisão de segurança de 16/12/2026 (depois das Fases 0–9)

- **Crítico — guard contornável** (`HeimdallGuard`): a rota do guard era `^/heimdall(/.*)?$` e a checagem de auth olhava `normalizedPath()` cru. Comprovado com testes:
  - `/heimdall;x/api/metrics` nem passava pelo guard (o JAX-RS ignora parâmetros de matriz e atendia): sem token, sem checagem cross-site e **mesmo com `heimdall.enabled=false`**;
  - `/heimdall/api;x=1/metrics` passava pelo guard mas não "parecia" API: 200 sem token;
  - com `quarkus.http.root-path=/app`, `/app/heimdall/api/metrics` respondia 200 sem token (o caminho vinha com o prefixo).
  Correção: o guard roda em toda requisição e decide pelo caminho canônico (sem o mount point, sem `;...`, barras repetidas colapsadas). Testes: `RootPathAuthTest`, `GuardPathsTest` e variantes em `HeimdallAuthTest`, `HeimdallDisabledTest`, `HeimdallGuardTest`. Conferido também no jar do demo em modo prod.
- **Força bruta pelo header**: só o `/auth/login` tinha limite; `Authorization: Bearer` aceitava tentativas sem fim. Agora o `LoginThrottle` é compartilhado (20 erros/min, depois 429; quem já tem o cookie continua entrando).
- **`.jfr` com segredos**: a configuração `profile` grava variáveis de ambiente, system properties e os argumentos da JVM (onde costuma estar `-Dheimdall.auth.token=...`). Esses três eventos ficam de fora (`JfrSecretsTest`).
- **Config**: mascarava só pelos fragmentos do trace; agora também `*key`, `*pass`, `*dsn`, `*salt`, `*pwd*`, `*passphrase*`, `*private*`, senha de URL com `/` e `password="com espaço"`.
- `Origin` checado quando o navegador não manda `Sec-Fetch-Site` (navegadores antigos, WebSocket).
- `ProfilingSession.stop()` fechava o stream segurando o lock que o callback do JFR usa (risco de deadlock); agora fecha fora.
- `DELETE /logs/loggers/{nome}` de um logger inexistente criava o logger; agora 404.
- CI com `permissions: contents: read`.
- **Limitações tratadas logo depois:**
  - sessão: o cookie era um HMAC do token, válido até o token mudar. Agora é um id aleatório (256 bits) guardado em memória com expiração (`heimdall.auth.session-ttl`, padrão 12h, também no `Max-Age` do cookie). O logout revoga no servidor e um restart encerra todas; no máximo 1000 sessões, e a mais perto de expirar abre espaço (`SessionTokensTest`).
  - limite de tentativas: era global, e qualquer um bloqueava o login de todos. Agora é por endereço do cliente (até 10 mil endereços em memória), respeitando `quarkus.http.proxy.proxy-address-forwarding` atrás de proxy. Aviso no startup para token com menos de 16 caracteres.
- **Ainda em aberto:** logs capturados e caminhos de URL nos traces não passam pelo `Redactor` (a flag `logs` fica desligada em prod por isso). Atrás de proxy sem forwarding, todos os clientes dividem o limite do endereço do proxy.
- Matriz de compatibilidade rodada localmente (Java 21 e 25 × Quarkus 3.20.6, 3.27.6, 3.33.5, 3.34.5): as 8 passam. Dois problemas de teste apareceram e foram corrigidos:
  - no 3.27 o framework de teste liga `quarkus.test.rest-assured.enable-logging-on-failure`, e o RestAssured guarda cópia de cada resposta para imprimir em caso de falha — com o heap dump (centenas de MB) a JVM de teste estourava a memória. O teste agora baixa o dump com o `HttpClient` do JDK direto para arquivo;
  - `ThreadCpuSamplerTest` exigia a thread de teste em primeiro lugar, mas no GraalVM a thread do compilador JIT às vezes gasta mais CPU na janela de 300 ms; agora basta estar no top, e a ordem é verificada.
- 242 testes no core.

### Levantamento de 16/12/2026 — Fase 9 (métricas da aplicação, P13)

- `appmetrics/AppMetricsResource`: `GET /heimdall/api/app-metrics` lista todos os meters do `MeterRegistry` (nome, tipo, unidade, descrição, tags); `GET /app-metrics/value?name=&tag=chave:valor` lê um (ou todos com aquele nome, se as tags não fixarem um). Tempos sempre em ms, independente da unidade base do registry; valores acumulados (o cliente deriva taxas). Sem registry na app: `available: false`, sem erro.
- UI: página **Metrics** (grupo app): lista filtrável (jvm.*, process.*, system.* ocultos por padrão — as páginas da JVM já mostram), até 8 meters acompanhados, guardados no `localStorage`, polling de 3 s, 5 min de série no cliente. Counter → por segundo; timer/summary → média por intervalo, taxa ou máximo; gauge → valor.
- O gráfico do `MetricsChart` foi extraído para `components/SeriesChart` (área + máximo tracejado opcional), usado pelas duas páginas.
- Demo: `quarkus-micrometer-registry-prometheus` e meters próprios (`demo.orders.created`, `demo.orders.amount`, `@Timed demo.orders.report`).
- Débito antigo resolvido: o core não impõe mais registry Prometheus à aplicação (só `quarkus-micrometer`; o registry é dependência de teste).
- Testes: `AppMetricsApiTest` (lista, counter por tag, timer em ms, gauge, várias séries, 404/400), Vitest de `series.ts`. 215 testes no core.

### Levantamento de 16/12/2026 — Fase 8 (JFR, P12)

- Flag nova `heimdall.features.jfr` (sensível). `/features` também a reporta `false` quando o JFR não existe na JVM (`profiling/JfrSupport`, ex.: imagem nativa sem JFR).
- **Flame graph sem agente** (`ProfilingSession`): `RecordingStream` sob demanda com `jdk.ExecutionSample` a cada 20 ms, dobrado numa árvore de chamadas (até 128 frames de profundidade, até 50 mil nós; `GET /profiling/flamegraph` corta o que tem menos de 0,1% das amostras). Para sozinho após 5 min sem leitura pela UI.
- **Pinning de virtual threads**: `jdk.VirtualThreadPinned` (≥ 20 ms) com duração, thread e stack, num anel de 100 (`GET /profiling/pinned`). No JDK 24+ `synchronized` não prende mais (JEP 491) — o teste correspondente só roda até o 23.
- **Gravação JFR** (`JfrRecorder`): uma por vez, configuração `profile`, até 10 min e 200 MB; o download para a gravação, grava num diretório temporário só do dono, transmite e apaga, e descarta a gravação.
- UI: página **Profiling** (grupo jvm, só com a flag): icicle em SVG próprio (zoom por clique, busca que destaca frames, cor por pacote: app quente, JDK/framework frios), tabela de pinning com stack expansível, gravar/parar/baixar `.jfr`.
- Demo: `slowReport` faz ~50 ms de CPU real (`reconcile`) para aparecer no flame graph. O e2e do CI agora liga as flags sensíveis que as páginas testadas usam (faltava desde a Fase 7).
- Testes: `ProfilingApiTest` (árvore com o método que queima CPU, gravação baixada começa com `FLR` e some depois do download), `PinnedEventsTest`, `FeatureFlagsTest` (403), Vitest de `flame.ts`. 209 testes no core.

### Levantamento de 16/12/2026 — Fase 7 (operação em runtime, P11)

- **Logs** (`runtime/LogCapture`): `Handler` no logger raiz do JBoss LogManager, instalado no startup quando `heimdall.features.logs` está ligado. Guarda os últimos 1000 registros (mensagem até 4 KB, stack até 8 KB) e ignora `com.fischer.heimdall.*` e `io.quarkus.websockets*` (para o envio não gerar log que vira o próximo envio). Lotes enviados a cada 1 s pelo WebSocket `/heimdall/ws/logs` (o histórico vai no `@OnOpen`); `GET /heimdall/api/logs/recent`.
- **Níveis** (`LoggersResource`): lista todos os loggers (nível próprio e efetivo), `PUT` muda e guarda o nível anterior, `DELETE` devolve. Flag própria `log-levels`.
- **Config** (`ConfigResource`): todas as propriedades com valor, fonte e ordinal; mascara pelo nome (`Redactor.isSensitiveName`, o mesmo dos traces) e credenciais dentro de valores (`//user:pass@`, `password=`). Extensões lidas de `META-INF/quarkus-extension.properties` (+ nome do `.yaml`).
- **Scheduler** (`SchedulerResource`): jobs com execução anterior/próxima, atrasado, pausado; pause/resume com a flag `scheduler-control`. Os jobs do Heimdall ficam de fora. **Pendente:** "disparar agora" — a API do Quarkus 3.34 não tem como executar um `@Scheduled` sob demanda.
- **Cache**: módulo novo **`heimdall-cache`** (depende de `heimdall-core` e `quarkus-cache`): lista caches e tamanho (Caffeine) e invalida um ou todos (flag `cache-control`). Entrou no CI (matriz) e na release.
- Flags novas em `Feature`: `logs`, `log-levels`, `config`, `scheduler-control`, `cache-control` (todas sensíveis: desligadas em prod se não configuradas).
- UI: página **Runtime** com abas Logs (ao vivo, filtro por nível/texto, pausar, stack expansível), Loggers (filtro, "set X to DEBUG" para um nome novo, reset), Config (fontes ruidosas ocultas por padrão, extensões ao lado), Scheduler e Cache (só aparece com o módulo).
- Demo: usa `heimdall-cache`, tem `GET /orders/summary/{prefix}` com `@CacheResult`, chamado pelo gerador de carga.
- Testes: `RuntimeApiTest` (captura, filtro dos próprios logs, níveis, config mascarada, extensões, pause/resume), `FeatureFlagsTest` (403 com as flags desligadas), `CacheResourceTest` no módulo novo. 204 testes no core + 4 no cache.

### Tracing (revisão anterior)

Já feitos antes desta revisão: `tags` automáticas por parâmetro + `Heimdall.tag()`, captura de request/response body com redação de campos sensíveis, contexto de trace em Vert.x context locals.

---

## 2. Pendências de validação

- ~~**Nomes das métricas Agroal**~~ — conferidos em 17/12/2026 no bytecode do `quarkus-agroal` 3.34.5 (`AgroalMetricsRecorder`): `agroal.active.count`, `available.count`, `awaiting.count`, `max.used.count`, `leak.detection.count` e a tag `datasource` existem como o `AgroalConnection` espera. Não rodei uma app com datasource de verdade.
- **`ubuntu-latest` vai migrar para Ubuntu 26:** acompanhar o primeiro build do CI e da release depois da troca.

### Pendências de 16/12/2026 (depois das Fases 0–9, da revisão e do Maven Central)

**Primeira publicação no Maven Central — ações do dono do repositório** (detalhes no `RELEASING.md`):
1. Entrar em central.sonatype.com com "Sign in with GitHub" (namespace `io.github.fischerrobson` é verificado sozinho) e gerar o User Token.
2. Gerar a chave GPG, enviar a pública para `keys.openpgp.org` (confirmar o e-mail) e `keyserver.ubuntu.com`.
3. Cadastrar os secrets `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`, `GPG_PRIVATE_KEY`, `GPG_PASSPHRASE`.
4. Push dos commits locais da `master` e rodar o ensaio (*Actions → Release → Run workflow*, nada é publicado).
5. Primeira release: `## [Unreleased]` → `## [0.2.0] - data` no CHANGELOG, commit, `git tag v0.2.0 && git push origin v0.2.0`.

**Validação que só acontece no CI (no primeiro push):**
- Testes e2e do Playwright nunca rodaram: localmente falta `libnspr4` no WSL (`sudo npx playwright install-deps chromium` resolve). Cobrem login e todas as páginas, inclusive Runtime, Profiling e Metrics.
- Matriz Java 21/25 × Quarkus 3.20–3.34 passou localmente; confirmar no CI.
- O job de e2e sobe o demo em modo prod e liga as flags sensíveis que os testes usam; se uma página nova entrar no e2e, a flag dela precisa entrar lá também.

**Técnicas em aberto:**
- Logs capturados e caminhos de URL nos traces não passam pelo `Redactor` (por isso a flag `logs` fica desligada em prod).
- Atrás de proxy reverso sem `quarkus.http.proxy.proxy-address-forwarding`, todos os clientes dividem o limite de tentativas de token do endereço do proxy.
- Scheduler sem "disparar agora": o Quarkus 3.34 não tem API para executar um `@Scheduled` sob demanda.
- Fora do plano de 16/12: card no Quarkus Dev UI (depende da extensão, P5) e detecção de N+1 (depende dos spans de SQL, P3).

---

## 3. Próximas etapas (por prioridade)

> **O plano de execução de tudo o que segue (P1–P7, lacunas novas e débitos) está no [`PLANO.md`](PLANO.md)**, em fases 10–24.

### P1 — Fase 4: alertas
- `AlertService` avaliando cada snapshot do `MetricsCollector`: heap %, CPU %, threads bloqueadas, uso de pool (Agroal/Hikari), lag do Kafka, deadlocks.
- Limiares em `application.properties` (`heimdall.alert.*`), com histerese/duração mínima para não piscar.
- `/heimdall/api/alerts` (ativos + recentes), push pelo WebSocket existente, badge no cabeçalho, notificações do navegador opcionais.

### P2 — Tempo real unificado e estados de UI
- Estender o WebSocket para alertas e novos traces; remover a mistura polling/WebSocket entre páginas.
- Banner global de "desconectado" alimentado pelo estado de conexão.
- Adotar `LoadingState` / `EmptyState` / `ErrorState` (já criados) nas páginas existentes.

### P3 — Tracing mais profundo
- Spans de SQL (via Agroal/JDBC ou `StatementInspector` do Hibernate) — mostrar qual query pesou dentro do span do repository.
- Propagar `traceparent` em chamadas HTTP de saída (REST Client).
- Amostragem configurável (`heimdall.tracing.sample-rate`) e limite de tamanho do registro em bytes, não só em quantidade.
- Rastrear classes fora da convenção de nome (hoje só `*Resource/*Service/*Repository/*Dao` ou pacotes configurados).
- Detecção de N+1 (mesma query repetida dentro de um trace) — **bloqueada pelos spans de SQL** acima.
- (Filtros por duração/status e `exclude-paths`: concluídos na Fase 6, ver seção 1.)

### P4 — Segurança mínima (bloqueador para sair do ambiente local)
- Concluído na Fase 1 (ver seção 1): `heimdall.enabled` por perfil, token, flags por recurso. O CORS já não fica no core (só no `%dev` do demo) e as respostas de erro já não expõem `e.getMessage()`.
- Pendente: integração opcional com `quarkus-security` (papéis/OIDC) para quem já tem autenticação na aplicação.

### P5 — Fase 7: extensão Quarkus
Pré-requisitos já resolvidos: prefixo das rotas, módulo Docker opcional, pacotes `com.fischer.heimdall`, UI empacotada no jar e core sem configuração própria.
- Separar `runtime` / `deployment`; registrar beans e rotas pela extensão.
- Publicar no Maven Central (`io.github.fischerrobson:heimdall-quarkus`; o Central já está configurado).

### P6 — Longo prazo
Kubernetes (`heimdall-kubernetes`), Spring Boot starter, monitoramento multi-instância, `heimdall-standalone` (JMX/Actuator remoto), suporte a GraalVM native, tema claro.

### P7 — Ideia: Heimdall Desktop (registrada em 26/11/2026)
App desktop que **se conecta a qualquer JVM rodando na máquina**, sem adicionar dependência ao projeto monitorado. Seria um VisualVM/JConsole moderno com o dashboard do `heimdall-ui`. O desktop se justifica porque listar e se conectar a processos locais não é possível no navegador.

**Como funcionaria**
- Descoberta: `VirtualMachine.list()` (módulo `jdk.attach`) traz PID, main class e argumentos de cada JVM local.
- Conexão: `startLocalManagementAgent()` devolve a URL JMX, e os MXBeans (Memory, Threading, GC, OperatingSystem, Runtime) passam a ser lidos por `MBeanServerConnection`.
- Reaproveitamento: hoje `MetricsService`, `ThreadDumpService`, `HeapDumpService` e os detectores (Hikari, Kafka, Redis, RabbitMQ) usam `ManagementFactory` ou `getPlatformMBeanServer()` direto. A ideia é extrair uma abstração sobre `MBeanServerConnection` (local ou remota). Isso também é a base do `heimdall-standalone` do P6, então os dois andam juntos.
- Heap dump pelo `HotSpotDiagnosticMXBean` remoto; thread dump pelo `ThreadMXBean`.
- **Sem o agente embutido não há** traces HTTP, stats por método (`@HeimdallMonitor`) nem o grafo de beans CDI. Modo completo: se a JVM já tem o `heimdall-core`, o desktop detecta e usa o `/heimdall/api` dela.

**Stack**
- Electron como casca, com o `heimdall-ui`, mais um backend Java (Quarkus) empacotado com `jlink`, incluindo `jdk.attach` e `java.management`. O Tauri é uma alternativa mais leve, mas o backend continua sendo um processo Java.
- Instalador estimado em 150–200 MB. O `.exe` deve ser gerado num runner Windows do GitHub Actions.

**Pontos de atenção**
- A Attach API exige o mesmo usuário do SO e uma JVM compatível (HotSpot).
- JVMs do Windows não aparecem para um processo no WSL, e o contrário também vale: o desktop precisa rodar no mesmo ambiente das JVMs.

**MVP**
1. Lista de JVMs locais, com escolha da JVM e conexão.
2. Memória, CPU, GC e threads ao vivo; thread dump e heap dump.
3. Depois: detectores de pool e mensageria via JMX remoto, modo completo com o `heimdall-core`, várias JVMs em abas, alertas do P1.

### Levantamento de 16/12/2026 — lacunas e novas funcionalidades

Ordem sugerida, encaixando nas prioridades acima: a chave `heimdall.enabled` (já no P4) primeiro; depois P8 (percentis), P9 (métricas da JVM), P11 (logs) e P10 (histórico estendido). Os itens de JFR (P12) são o maior diferencial e entram logo depois dos alertas do P1.

#### P8 — Agregados e percentis por endpoint e por método
- Concluído na Fase 3 (ver seção 1).

#### P9 — Cobertura de métricas da JVM
- Concluído na Fase 4 (ver seção 1).

#### P10 — Histórico estendido
- Concluído na Fase 5 (ver seção 1).

#### P11 — Operação em runtime (estilo Actuator)
- Concluído na Fase 7 (ver seção 1), exceto "disparar agora" no scheduler (sem API no Quarkus).

#### P12 — Diferenciais com JFR
- Concluído na Fase 8 (ver seção 1).

#### P13 — Métricas da aplicação (Micrometer)
- Concluído na Fase 9 (ver seção 1).

#### Qualidade e projeto
- Card no Quarkus Dev UI (junto com a extensão do P5).

---

## 4. Débitos menores encontrados na revisão

- Mais testes: os mappers de exceção por resource e os caminhos de detecção via CDI (Redis/RabbitMQ) seguem sem teste.
