# Plano de execução — tudo o que falta no Heimdall (16/12/2026)

Junta o que estava aberto no `IMPROVEMENTS.md` (P1–P7, débitos, pendências) e as lacunas
levantadas depois das Fases 0–9. As fases seguem a ordem de dependência e de valor: as
primeiras são baratas e resolvem problemas do dia a dia; as últimas são produtos novos.

**Regras de cada fase** (as mesmas das Fases 0–9):
- Um commit por fase, na `master`.
- Seção 1 do `IMPROVEMENTS.md` e `CHANGELOG.md` atualizados.
- Passam: `./mvnw verify`, e na UI `npm run lint`, `npm run build` e `npm test`.
- Nenhuma dependência nova no core sem necessidade.
- Funcionalidade nova que expõe dado sensível ou que pausa/altera a JVM ou a aplicação
  fica atrás de uma flag em `heimdall.features.*`, desligada em prod.
- Página nova ganha um smoke test e2e. A flag dela entra no job de e2e do CI.

Status: ☐ a fazer · ◐ em andamento · ☑ feito

---

## Bloco A — Diagnóstico e operação (valor imediato, sem dependências novas)

### Fase 10 — Diagnóstico da JVM ☑
- **Histograma de classes ao vivo** (`GC.class_histogram` via MBean `DiagnosticCommand`):
  - top N classes por bytes e por instâncias, com totais;
  - opção "só vivos", que faz um full GC antes, ou "todos", sem GC;
  - diff entre duas capturas, feito na UI.
  - Flag `heap-histogram` (sensível): a captura percorre o heap num safepoint.
- **Flags da JVM**:
  - `VM.flags`, com as flags efetivas e ergonômicas;
  - coletor, `MaxRAMPercentage` e afins;
  - argumentos de linha de comando, com segredos mascarados e mostrados só com a flag `config`.
- **Memória nativa (NMT)**: com `-XX:NativeMemoryTracking=summary`, mostra reservado e
  comprometido por categoria. Sem NMT, explica como ligar.
- **Virtual threads**:
  - dump completo em JSON (`HotSpotDiagnosticMXBean.dumpThreads`, que enxerga as virtual threads);
  - resumo por container (executor) com a contagem;
  - stacks agrupadas por igualdade;
  - download do JSON.
- **Débitos**:
  - memória do Docker desconta `inactive_file` (page cache), como o `docker stats`;
  - o download de heap dump checa o status antes, para não baixar um `.hprof` que na verdade é JSON de erro.
- **UI**:
  - página **Diagnostics** (grupo jvm), com as abas Histogram, VM flags e Native memory;
  - virtual threads na página Threads.

### Fase 11 — Erros e eventos ☑
- **Página de erros**:
  - exceções agrupadas por tipo e local (primeiro frame da aplicação), juntando traces que
    falharam, métodos monitorados e logs `ERROR` com throwable;
  - contagem, primeira e última ocorrência, taxa no último minuto e um stack de exemplo
    (mascarado);
  - link para os traces daquele erro;
  - `GET/DELETE /heimdall/api/errors`.
- **Marcadores nos gráficos**: startup da aplicação, mudança de versão (`quarkus.application.version`),
  GC longo, nível de log alterado, job pausado, cache invalidado. Ficam num anel de eventos
  com `GET /heimdall/api/events` e aparecem como linhas verticais no `MetricsChart`.

### Fase 12 — Alertas (P1) ☑
- `AlertService` avalia cada coleta. Regras:
  - heap %;
  - CPU do processo;
  - threads bloqueadas;
  - deadlock;
  - uso de pool (Agroal/Hikari);
  - lag do Kafka;
  - p95 de endpoint;
  - taxa de erro de endpoint;
  - GC pausando mais de X% do tempo.
- Regras em `heimdall.alert.<regra>.threshold` e `.for` (duração mínima), com histerese
  para não ficar piscando. Estados: ok → pendente → disparado → resolvido.
- `GET /heimdall/api/alerts` (ativos e histórico), push pelo WebSocket, badge no cabeçalho,
  notificação do navegador (opcional, com permissão).
- **Notificações externas**: webhook genérico (JSON) e formato Slack, em
  `heimdall.alert.webhook.url`. Têm retry com backoff e nunca bloqueiam a coleta.
- Cada alerta também vira marcador da Fase 11.

### Fase 13 — Acesso e auditoria ☑
- **Dois níveis**:
  - `heimdall.auth.token` (admin) e `heimdall.auth.read-token` (só leitura);
  - a sessão guarda o nível;
  - ações (POST/PUT/DELETE, heap dump, JFR, níveis de log, jobs, cache, GC) exigem admin
    e respondem 403 para leitura;
  - a UI esconde as ações.
- **Auditoria**: anel com as ações sensíveis (quem: sessão/endereço/nível; o quê; quando;
  resultado), também escrito no log da aplicação (`heimdall.audit`), com `GET /heimdall/api/audit` (admin).
- **Pacote de incidente**: `GET /heimdall/api/incident` (admin) baixa um zip com:
  - métricas (3 min e 1 h);
  - thread dump;
  - últimos traces;
  - stats de endpoints e métodos;
  - erros;
  - alertas;
  - eventos;
  - logs, se a flag permitir;
  - config mascarada, se a flag permitir;
  - flags da JVM.
  Botão no cabeçalho.

### Fase 14 — Tempo real unificado e estados de UI (P2) ☑
- Um único WebSocket `/heimdall/ws/live` com canais (métricas, alertas, traces novos, eventos),
  com assinatura por página. As páginas que fazem polling (endpoints, beans, traces, erros)
  passam a receber push.
- Banner global de "desconectado / reconectando".
- `LoadingState` / `EmptyState` / `ErrorState` em todas as páginas antigas.
- Manter `/heimdall/ws/metrics` por compatibilidade.

---

## Bloco B — Tracing e dados da aplicação

### Fase 15 — Tracing mais profundo (P3, parte 1) ☑
- **Amostragem**: `heimdall.tracing.sample-rate` (0–1). Traces com erro ou lentos
  (acima de `slow-threshold`) são sempre guardados. As stats de endpoint continuam contando tudo.
- **Limite em bytes** para o registro de traces, além da quantidade.
- **Classes fora da convenção**: `heimdall.tracing.include` por anotação ou por glob de classe.
- **Chamadas HTTP de saída**: span por chamada do REST Client (destino, método, status,
  tempo) e propagação de `traceparent`.
- **OpenTelemetry**: se a app usa `quarkus-opentelemetry`, o trace guarda o trace id do
  OTel e a UI mostra um link configurável (`heimdall.tracing.otel-link=https://jaeger/trace/{traceId}`).
  O Heimdall aceita `traceparent` de entrada.

### Fase 16 — Módulo `heimdall-hibernate` (P3, parte 2) ☑
- Estatísticas do Hibernate ORM:
  - queries/s;
  - queries mais lentas;
  - entidades carregadas e buscadas;
  - acertos do cache de segundo nível;
  - transações.
- **Spans de SQL** dentro do trace, via `StatementInspector` + tempo por statement,
  com SQL normalizado e parâmetros nunca exibidos.
- **Detecção de N+1**: a mesma query normalizada repetida N vezes no mesmo trace marca o
  trace e aparece na página de erros/avisos.
- Página **Database** (só aparece com o módulo).

### Fase 17 — Módulo `heimdall-health` ☑
- Lê os checks da SmallRye Health da aplicação (liveness, readiness, startup), com estado,
  dados e histórico de mudanças.
- Uma regra de alerta para check DOWN e um marcador no gráfico.

### Fase 18 — Integração com `quarkus-security` (P4) ☑
- Modo alternativo ao token: `heimdall.auth.mode=quarkus-security`. Usa a identidade da
  aplicação (OIDC, form, basic) e mapeia os papéis `heimdall.auth.roles.read` e `.admin`.
- A auditoria passa a registrar o usuário.

---

## Bloco C — Plataforma

### Fase 19 — Extensão Quarkus e Dev UI (P5) ☑
- Separar `heimdall-core` em uma extensão (`runtime` e `deployment`). O processamento em
  build time substitui a reflexão em runtime (`RouteTemplates`, grafo de beans via
  `BeanDiscovery`, interceptor registrado pela extensão).
- Card no **Quarkus Dev UI**, com link para o dashboard e alguns números.
- Coordenadas: `io.github.fischerrobson:heimdall-quarkus` (o core vira artefato de compatibilidade).
- A imagem nativa entra aqui: com o processamento em build time, registrar reflexão e
  recursos; JFR e heap dump continuam indisponíveis lá, como `/features` já informa.

### Fase 20 — Fonte de dados remota (base do P6/P7) ☑
- Abstração `JvmSource` sobre `MBeanServerConnection`. Local é o padrão; remota via JMX.
  `MetricsService`, `ThreadDumpService`, `HeapDumpService`, os diagnósticos e os detectores
  passam a usá-la.
- **`heimdall-standalone`**: app Quarkus que se conecta por JMX a qualquer JVM (local, via
  Attach API, ou remota) e serve o mesmo dashboard. Sem o agente na JVM-alvo não há
  traces, stats por método nem o grafo de beans, e a UI esconde essas páginas.

### Fase 21 — Multi-instância e Kubernetes (P6) ☑
- **Agregador**: um Heimdall "hub" lista instâncias (configuradas, ou descobertas pelo
  Kubernetes) e consulta a API de cada uma. A UI ganha seletor de instância e uma visão
  comparativa (heap, CPU, p95 e erros lado a lado).
- **`heimdall-kubernetes`**: descoberta por label, dados do pod (requests/limits,
  restarts, eventos) e probes.

### Fase 22 — Heimdall Desktop (P7) ☑
- Electron (ou Tauri) com o `heimdall-ui`, mais o `heimdall-standalone` empacotado com `jlink`.
- Fluxo: lista de JVMs locais → conectar → dashboard. Se a JVM tem `heimdall-core`, usa
  o modo completo pela API dela.
- Builds para Windows, macOS e Linux no GitHub Actions; instaladores anexados à release.

### Fase 23 — Spring Boot starter (P6) ✔
- `heimdall-common` (sem framework): o código compartilhado, a UI, o `version.properties` e o índice jandex; o core estende suas classes base.
- `heimdall-spring-boot-starter` (Spring Boot 4.2, Spring MVC): filtro de trace, aspect de stats de métodos, guard por token, coletor, WebSocket `/heimdall/ws/live`, controller da API (auth, features, métricas e histórico, traces, endpoints, grafo de beans do `ApplicationContext`, threads), forward do dashboard e auto-configuração (`heimdall.enabled=true`).
- A UI esconde as páginas com `page.X=false` em `/features`; o starter desliga conns, runtime, metrics, errors, alerts, docker e database.
- Testado por `HeimdallStarterTest` (token, features, traces, stats e grafo); CI e release incluem o starter.
- Fica para depois: checks do Actuator, WebFlux, métricas do Micrometer, o que as páginas desligadas mostram.

### Fase 24 — Acabamento ✔
- Tema claro (variáveis CSS e alternância salva).
- Acessibilidade: navegação por teclado nos gráficos e no flame graph, contraste.
- Validar os nomes das métricas Agroal numa app com datasource (pendência antiga). *Feito no bytecode do `quarkus-agroal` 3.34.5; falta rodar numa app real.*
- Testes que faltam: mappers de exceção por resource, detecção de Redis/RabbitMQ via CDI.

---

## Fora do plano

- **Persistir histórico entre restarts:** o Heimdall é uma janela do processo vivo. Para
  histórico longo, o caminho é exportar para Prometheus/OTel.
