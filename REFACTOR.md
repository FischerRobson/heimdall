# Plano de refactor — alinhar o código ao padrão do autor

Referência de padrão: o código escrito à mão até o commit `909ae23` ("a lot of changes...").
Tudo depois disso foi gerado com Claude e se afastou desse padrão em vários pontos.

## 0. Antes de começar

- Commitar o trabalho em aberto (heimdall-health, página de checks, `AlertSource`) para o refactor ter diff limpo.
- Um commit por fase abaixo; cada fase termina com `./mvnw verify`, `npm run lint`, `npm run typecheck`, `npm test` e `npx playwright test` verdes.
- Nenhuma mudança de comportamento, de endpoint ou de JSON. Os testes existentes (78 classes Java, Vitest, Playwright) são a rede.

## 1. Padrões extraídos do código original

### Backend
| Tema | Padrão do autor | O que eu fiz |
|---|---|---|
| Comentários | quase nenhum, só nomes | ~1.000 linhas de comentário/Javadoc em `main`, ~120 em `test` |
| DTOs | classes Lombok: `@Getter @Builder`, `@Getter @AllArgsConstructor`, ou `@Getter @Setter @NoArgsConstructor` | 43 arquivos com `record` |
| Injeção | `private final` + `@RequiredArgsConstructor` | `@Inject` em campo em 20 classes |
| Config | `@ConfigProperty` em campo package-private | `ConfigProvider.getConfig()` inline em 8 classes |
| Resource | fino, só delega ao service, retorna `Response.ok(...).build()`, 4 `@ServerExceptionMapper` locais via `ExceptionMappers` | 17 resources sem os mappers; vários com lógica própria e métodos privados |
| Construção | `X.builder()...build()` | construtores posicionais de record |
| Log | não usava | `Logger.getLogger` do JBoss em 12 classes |
| Imports | tudo importado | nomes totalmente qualificados no meio do código (~35 ocorrências em 20 arquivos) |

### Frontend
| Tema | Padrão do autor | O que eu fiz |
|---|---|---|
| Comentários | nenhum | 217 linhas (Javadoc em componente, comentários inline, `{/* */}` no JSX) |
| Componente | `export function X({ data }: Props)` com `interface Props` | props tipadas inline `({ a }: { a: string })` |
| Tipos | `types/*.ts` com `interface` | ok, manter |
| Estilo | sem `;`, aspas simples, Tailwind | ok, manter (eslint Rocketseat já garante) |

## 2. Backend

### 2.1 Zero comentários
- Remover todos os comentários e Javadoc de `main` e `test` em todos os módulos, inclusive os poucos do código original (`// strategy 1 — ...`).
- Onde o comentário explica algo que importa, transformar em nome: extrair método (`detectViaJmx`, `skipFrameworkInternals`), constante (`CONNECTIONS_CHECK_INTERVAL_MS`) ou nome de variável.
- Maiores alvos: `HeimdallGuard`, `TraceFilter`, `HeimdallInterceptor`, `ErrorRegistry`, `HeapDumpService`, `DockerService`, `Feature`, `TraceContext`, `Redactor`, `MethodStats`.

### 2.2 DTOs: record → Lombok
- DTO serializado em JSON e montado com muitos campos → `@Getter @Builder`, construído com `builder()`.
- DTO pequeno (2–4 campos) → `@Getter @AllArgsConstructor`, igual `BeanNode`.
- DTO mutável acumulado em loop → `@Getter @Setter @NoArgsConstructor`, igual `MemoryInfo`.
- Arquivos: `diagnostics/{NativeMemory,ClassHistogram,VmInfo,VirtualThreadsDump}`, `profiling/{PinnedEvent,FlameNode,ProfilingSession}`, `beans/{MethodStatsView,BeanStatsView}`, `endpoints/EndpointStatsView`, `metrics/{GcEvent,GcActivity,MemoryPoolsInfo,ThreadCpu,ContainerLimits,ProcessInfo}`, `history/AggregatedSnapshot`, `alerts/Alert`, `errors/ErrorGroup`, `events/HeimdallEvent`, `security/AuditEntry`, `runtime/LogEntry`, `live/LiveMessage`, `appchecks/{HealthChange,HealthCheckState}`, `hibernate/SqlStats`.
- Records aninhados dentro de resources/services (`AppMetricsResource`, `CacheResource`, `AlertsResource`, `AuthResource`, `LoggersResource`, `ConfigResource`, `SchedulerResource`, `AlertService`, `BeansService`, `SessionTokens`, `LoginThrottle`, `HeimdallGuard`, `RateWindow`, `LatencyHistogram`, `JfrRecorder`, `JfrSupport`, `LiveSocket`): os que são payload de request/response viram classe própria no pacote (fora do resource); os puramente internos ver decisão D2.
- Testes que constroem esses objetos passam a usar `builder()`.

### 2.3 Injeção e configuração
- `@Inject` em campo → `private final` + `@RequiredArgsConstructor` em: `AlertService`, `LiveHub`, `MetricsService`, `GcEventListener`, `ErrorRegistry`, `SessionTokens`, `LogCapture`, `OutgoingCallFilter`, `ThreadDumpService`, `BeansService`, `AppMetricsResource`, `ChecksResource`, `HealthMonitor`, `DatabaseResource`, `SqlRecorder`, `NPlusOneDetector`, `HeimdallStatementInspector`, conectores `Agroal/Redis/RabbitMQ`.
- `Instance<AlertSource>` também entra como `private final`.
- `ConfigProvider.getConfig()` com chave fixa → `@ConfigProperty` em campo (`TraceResource`, `EventLog`, `AgroalConnection`, `AlertNotifier`, `IncidentResource`).
- Chaves dinâmicas (`heimdall.alert.<regra>.*` em `AlertService`, leitura geral em `ConfigResource`, `HeimdallSettings`) → `Config` injetado como `private final`, sem `ConfigProvider` estático.

### 2.4 Resources finos
- Mover lógica para services novos ou existentes:
  - `AppMetricsResource` → `AppMetricsService` (listar/ler meters do Micrometer)
  - `ConfigResource` → `ConfigService` (redação e agrupamento por fonte)
  - `LoggersResource` → `LoggersService`
  - `SchedulerResource` → `SchedulerService`
  - `CacheResource` → `CacheService`
  - `IncidentResource` → `IncidentService` (montagem do zip)
  - `DiagnosticsResource`, `ProfilingResource`, `DatabaseResource`, `DockerResource`: tirar os métodos privados para o service correspondente.
- Todo endpoint retorna `Response.ok(...).build()` (hoje metade retorna o DTO direto).
- Os 4 `@ServerExceptionMapper` delegando a `ExceptionMappers` em todos os resources, como em `MetricsResource`. Hoje faltam em: `Diagnostics`, `AppMetrics`, `Profiling`, `Checks`, `Database`, `Cache`, `Alerts`, `Errors`, `Audit`, `Auth`, `Features`, `Loggers`, `Config`, `Scheduler`, `EndpointStats`, `Incident`, `Events` (e `Docker` tem só 2).
- `@Path` + `@RequiredArgsConstructor` + (decisão D1) `@HeimdallMonitor` como cabeçalho padrão.

### 2.5 Miscelânea
- `Logger.getLogger(...)` → `@JBossLog` do Lombok (mantém o padrão por anotação, mesmo backend de log do Quarkus).
- Eliminar nomes qualificados inline (`com.fischer.heimdall.errors.ErrorRegistry`, `jakarta.enterprise.inject.Instance` etc.) → `import`.
- Classes grandes, quebrar só onde há duas responsabilidades claras:
  - `DockerService` (348) → cliente/conexão + leitura de containers + stats
  - `TraceFilter` (318) → filtro + decisão de amostragem/exclusão
  - `ErrorRegistry` (271) → agrupamento + fingerprint
  - `HeimdallGuard` (222) → checagem de origem/CSRF + autenticação
  - `RabbitMQConnection`/`RedisConnection` → um método por estratégia, sem comentários de "strategy N"

## 3. Frontend

### 3.1 Zero comentários
- Remover os 217, incluindo Javadoc de componente e comentários em constantes (`// 5 minutes at 3 s`, `// monospace 11px`) → nome da constante carrega o sentido.

### 3.2 Camada headless (lógica sem markup) — `src/hooks/`
| Hook | Substitui |
|---|---|
| `useResource<T>(path, { pollMs? })` → `{ data, error, loading, reload }` | o bloco `fetch` + `res.ok ? res.json()` + `useState` erro/dado + `useCallback load` + `setInterval`, repetido em ~20 arquivos |
| `useAction(fn)` → `{ run, running, result, error }` | botões que disparam POST (`run gc`, dump, heap dump, mudar nível de logger, limpar cache, JFR) |
| `usePersistentState(key, initial)` | `localStorage` manual (métricas observadas, preferências) |
| `useTabs(tabs, initial)` | estado de aba em Diagnostics/Runtime/Database |
| `useToggleSet<K>()` / `useExpanded()` | linhas expansíveis (ThreadRow, SpanRow, ErrorRow, ConnectionCard) |
| `useFilter(items, predicate)` + `useSearch()` | busca + filtro por estado/método/status (Threads, Traces, Logs, Loggers, Config, Histogram, Endpoints, Errors) |
| `useSort(items, columns)` | tabelas ordenáveis (Endpoints, Histogram, Database) |

E `utils/api.ts` ganha `getJson<T>(path)` / `postJson<T>(path, body?)`, usados pelos hooks; nenhum componente chama `fetch` direto.

### 3.3 Hooks de página — `pages/<x>/use<X>.ts`
Cada página separa o estado em um hook headless e fica só com composição:
`useThreadDump`, `useTraces`, `useBeansGraph`, `useConnections`, `useDocker`, `useAppMetrics`, `useMemory`, `useEndpoints`, `useLogs`, `useLoggers`, `useErrors`, `useAlerts` (já existe), `useProfiling`, `useHistogram`, `useDatabase`, `useChecks`.

### 3.4 Primitivos de UI — `src/components/ui/`
Extraídos dos padrões repetidos (classes Tailwind copiadas 8–23 vezes):
- `Card` (`bg-gray-900 border border-gray-700 rounded-xl p-5`) — hoje duplicado em `MemoryPage.Card`, cards de `components/*Info`
- `SectionTitle` (`font-mono text-xs tracking-widest uppercase text-gray-500`, 14 páginas; já existe local em `TracePage`)
- `Button` com variantes `primary` / `ghost` (23 cópias da classe de botão)
- `StatusPill` / `Badge` (Checks, Alerts, Connections, Threads, Trace)
- `StatTile` (valor + unidade + rótulo; `MemoryInfo`, `NativeMemoryInfo.Stat`, `ThreadDumpPage.StatCard`)
- `ProgressBar` (`MemoryInfo`, `MemoryPage.UsageBar`, `ConnectionsPage.getUsageBar`)
- `KeyValueList` (`TracePage.KVRow`, `ConnectionsPage.StatKVList`, `ChecksPage` `dl`)
- `DataTable` (18 `<table>` com o mesmo cabeçalho/linha), usando `useSort`
- `SearchInput`, `SegmentedFilter` (11 inputs de busca, 8 grupos de filtro)
- `Tabs` (usando `useTabs`)
- `Collapsible` / `ExpandableRow` (usando `useExpanded`)
- `PageLayout` (`p-6 max-w-full` + cabeçalho com título e ações) e `PageState` já existente
- Botões e stats passam a ter `interface Props` explícita, no padrão de `MemoryInfo`.

### 3.5 Componentes de domínio — `pages/<x>/components/`
Tirar os componentes internos dos arquivos de página:
- `TracePage` (650): `TraceList`, `TraceRow`, `TraceDetail`, `SpanRow`, `SpanWaterfall`, `TraceFilters`
- `BeansPage` (548): `BeanGraph` (xyflow), `BeanNodeCard`, `BeanSidePanel`, `MethodTable`
- `ThreadDumpPage` (433): `ThreadRow`, `ThreadStats`, `DumpHistory`, `ComparePanel`, `DiffList`
- `ConnectionsPage` (379): `TypeSection`, `ConnectionCard`
- `DockerPage` (326): `HostSummary`, `ClusterSection`, `ContainerCard`
- `MetricsChart` (331): separar `useMinuteHistory` e `exportCsv` do componente de gráfico
- `MemoryPage`: `PoolRows`, `GcTimeline`
- `App.tsx`: `Sidebar`/`NavItem`, `Header`, `AlertBadge`, `DisconnectBanner`, e `NAV`/`PAGES` em `navigation.ts`

### 3.6 Utilitários e constantes compartilhados
- `utils/format.ts`: concentrar `ms`/`formatMs`, `formatBytes`/`formatMemory` (Docker), `ago` (hoje em `pages/errors/ago.ts` e importado por Alerts e Checks), `simpleName` (duplicado em Beans e Errors), `formatTime`, `duration`, `when`.
- `utils/colors.ts`: `THREAD_STATE_COLORS` (duplicado em `TopThreads` e `ThreadDumpPage`), `HTTP_METHOD_COLORS` (Trace e Endpoints), cores de status, `SERIES_COLORS`, `LOG_LEVEL_COLORS`.
- Nenhum import entre páginas (`pages/a` → `pages/b`).
- Cores hex em `style={{}}` (138 literais) → classes Tailwind quando fixas; ficam em `style` só as dinâmicas.

## 4. Ordem de execução
1. Commit do WIP atual.
2. Backend 2.1 (comentários) — mecânico, risco zero.
3. Backend 2.3 + 2.5 (injeção, config, log, imports).
4. Backend 2.2 (records → Lombok) — maior diff; ajustar testes junto.
5. Backend 2.4 (resources finos + mappers).
6. Front 3.1 + 3.6 (comentários, utils, cores).
7. Front 3.2 (hooks headless + `api.ts`) migrando página por página.
8. Front 3.4 (primitivos de UI).
9. Front 3.3 + 3.5 (hooks e componentes por página), começando pelas maiores: Trace, Beans, Threads, Connections, Docker.
10. Atualizar README (estrutura de pastas) e CHANGELOG.

## 5. Decisões em aberto
- **D1 — `@HeimdallMonitor` nas classes do próprio Heimdall.** O original anotava services e resources, mas o `HeimdallInterceptor` hoje ignora tudo em `com.fischer.heimdall.*` (`IS_INTERNAL`), então a anotação não gera nada além do custo do interceptor. Recomendo remover de todas (19 classes) em vez de espalhar para as outras ~30.
- **D2 — records puramente internos** (chaves de mapa, tuplas de cálculo em `RateWindow`, `LatencyHistogram`, `SessionTokens`, `LoginThrottle`): converter também para Lombok (`@Getter @AllArgsConstructor @EqualsAndHashCode`) para ter zero records, ou manter record só nesses casos internos.
- **D3 — Javadoc da API pública** (`Heimdall`, `HeimdallMonitor`): o Maven Central exige o jar de javadoc, mas não exige conteúdo. Zero comentários vale também aqui?
