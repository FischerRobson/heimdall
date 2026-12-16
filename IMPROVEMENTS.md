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

### Tracing (revisão anterior)

Já feitos antes desta revisão: `tags` automáticas por parâmetro + `Heimdall.tag()`, captura de request/response body com redação de campos sensíveis, contexto de trace em Vert.x context locals.

---

## 2. Pendências de validação

- **Nomes das métricas Agroal** (`agroal.active.count`, `agroal.available.count`…) foram escritos de memória — conferir em `/q/metrics` numa app com datasource e `quarkus.datasource.metrics.enabled=true`.
- **`ubuntu-latest` vai migrar para Ubuntu 26:** acompanhar o primeiro build do CI e da release depois da troca.
- **`npm run lint` não verifica TypeScript:** o script usa `--ext js,jsx`, então nenhum `.ts/.tsx` é analisado. Trocar para `--ext ts,tsx` (e corrigir o que aparecer) antes de colocar lint no CI.
- **Heap dump com erro** (409/501) é baixado pelo navegador como `.hprof` contendo o JSON de erro — melhorar com uma checagem antes do download.

---

## 3. Próximas etapas (por prioridade)

### P1 — Fase 4: alertas
- `AlertService` avaliando cada snapshot do `MetricsCollector`: heap %, CPU %, threads bloqueadas, uso de pool (Agroal/Hikari), lag do Kafka, deadlocks.
- Limiares em `application.properties` (`heimdall.alert.*`), com histerese/duração mínima para não piscar.
- `/heimdall/api/alerts` (ativos + recentes), push pelo WebSocket existente, badge no cabeçalho, notificações do navegador opcionais.

### P2 — Tempo real unificado e estados de UI
- Estender o WebSocket para alertas e novos traces; remover a mistura polling/WebSocket entre páginas.
- Banner global de "desconectado" alimentado pelo estado de conexão.
- Componentes compartilhados `LoadingState` / `EmptyState` / `ErrorState`.
- `:focus-visible` nos botões e cards (navegação por teclado).

### P3 — Tracing mais profundo
- Spans de SQL (via Agroal/JDBC ou `StatementInspector` do Hibernate) — mostrar qual query pesou dentro do span do repository.
- Propagar `traceparent` em chamadas HTTP de saída (REST Client).
- Amostragem configurável (`heimdall.tracing.sample-rate`) e limite de tamanho do registro em bytes, não só em quantidade.
- Rastrear classes fora da convenção de nome (hoje só `*Resource/*Service/*Repository/*Dao` ou pacotes configurados).

### P4 — Segurança mínima (bloqueador para sair do ambiente local)
- Autenticação opcional em `/heimdall/*` (ex.: `heimdall.auth.token` ou integração com `quarkus-security`).
- CORS configurável (hoje fixo em `localhost:5173`).
- Flags para desligar recursos sensíveis: heap dump, captura de bodies, cookies/headers.
- Não expor `e.getMessage()` cru nas respostas de erro fora de dev.

### P5 — Fase 7: extensão Quarkus
Pré-requisitos já resolvidos: prefixo das rotas, módulo Docker opcional, pacotes `com.fischer.heimdall`, UI empacotada no jar e core sem configuração própria.
- Separar `runtime` / `deployment`; registrar beans e rotas pela extensão.
- Publicar no Maven Central (`io.heimdall:heimdall-quarkus`).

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

---

## 4. Débitos menores encontrados na revisão

- Memória dos containers Docker inclui page cache (o `docker stats` desconta `inactive_file`).
- `quarkus.redis.port` não é uma propriedade real do Quarkus (`RedisConnection`).
- `MetricsService.getThreadInfo` chama `getThreadInfo(id)` uma vez por thread — usar a versão em lote.
- `HealthResource` tem a versão `"1.0.0"` fixa no código.
- Stats por método: um único erro deixa o método vermelho até `clear stats`, e exceções de cliente (ex.: `NotFoundException` → 404) contam como erro. Avaliar janela de tempo / taxa de erro e ignorar 4xx.
- Mais testes: frontend (Vitest) para utilitários como `diffDumps` e `toCsv`; os mappers de exceção por resource e os caminhos de detecção via CDI (Redis/RabbitMQ) seguem sem teste.
