# Changelog

All notable changes to Heimdall. The release workflow uses the section of a tag
(`## [X.Y.Z]`) as the body of its GitHub Release, so write entries for the people who
use Heimdall, not for its developers.

## [Unreleased]

### Breaking
- **New Maven coordinates:** the libraries are now `io.github.fischerrobson:heimdall-core` (and `heimdall-docker`, `heimdall-cache`), published to **Maven Central** — no token or extra repository needed. Releases no longer go to GitHub Packages. Java packages are unchanged (`com.fischer.heimdall.*`).

### Added
- Light theme, with a toggle in the header; the choice is saved and the OS preference is the default.
- The flame graph can be used from the keyboard (arrows move between frames, Enter zooms, Escape resets) and the charts expose their values to keyboard and screen readers.
- **`heimdall-spring-boot-starter`** (Spring Boot 4, Spring MVC): the same dashboard in a Spring application, on with `heimdall.enabled=true`. A servlet filter feeds requests, traces and endpoint stats; an aspect (when AspectJ is on the classpath) gives method stats and spans for the application's own `@Service`, `@Repository`, `@Controller` and `@Component` beans (`heimdall.tracing.packages` to change which); the bean graph comes from the `ApplicationContext`; the live socket, thread dumps, `heimdall.auth.token` / `.read-token`, `heimdall.traces.*`, `heimdall.history.*` and `heimdall.tracing.exclude-paths` work as in Quarkus. Pages Spring has no data for yet (connections, runtime, app metrics, errors, alerts, Docker, database) are hidden through `page.<name>=false` in `/heimdall/api/features`. The framework-free code now lives in the new `heimdall-common`, which `heimdall-core` extends.
- **Heimdall Desktop** (`heimdall-desktop`): an Electron app that runs `heimdall-standalone` on a bundled `jlink` runtime, on localhost with a per-run token, and opens on the list of local JVMs. Installers for Linux, Windows and macOS are attached to each release. The standalone now starts without a target and lets an admin pick a local JVM (`POST /heimdall/api/standalone/jvms`, local pids only); a JVM running Heimdall registers `com.fischer.heimdall:type=Dashboard`, so the standalone links to its full dashboard.
- **Hub and `heimdall-kubernetes`**: a Heimdall can watch other instances (`heimdall.hub.instances`, `heimdall.hub.token`) and compare them side by side on an Instances page, with a header selector that opens each one's dashboard; the hub only reads a fixed set of endpoints. The new optional `heimdall-kubernetes` module discovers instances by label (`heimdall.kubernetes.selector`) and shows the pods: requests and limits, restarts and how containers last ended, probes, events.
- **`heimdall-standalone`**: the dashboard for any JVM over JMX, by pid (Attach API), `host:port` or a JMX URL, with reconnection; pages that need Heimdall inside the JVM are hidden and the header names the JVM being read. Inside, everything now reads the JVM through a `JvmSource` (local MXBeans by default), GC notifications included; `/heimdall/api/source` says which JVM is shown and `/features` reports `agent`.
- **`heimdall-quarkus`, a Quarkus extension** (with `heimdall-quarkus-deployment`): route templates and the CDI bean graph worked out at build time instead of by reflection, `heimdall.tracing.include` binding the interceptor to classes without `@HeimdallMonitor`, a Dev UI card (dashboard, endpoints and beans with their counts), and native image support (reflection and resources registered; tested by `heimdall-quarkus-it`, also as a native image in CI). `heimdall-core` alone keeps working; the demo now uses the extension.
- **`heimdall.auth.mode=quarkus-security`**: the dashboard uses the application's own sign-in (OIDC, form, basic...) instead of tokens; `heimdall.auth.roles.admin` and `.read` map the application's roles to Heimdall's, anyone else gets 403, and the audit log records the user. The dashboard shows who is signed in when they lack a role.
- **`heimdall-health`**, an optional module: the application's SmallRye Health checks on a **Checks** page (status, kinds, data with secrets masked, history of changes), a chart marker on each change and a `health-down` alert for a DOWN check. Optional modules can now feed alert rules (`AlertSource`). The demo has a "warehouse" check that goes DOWN for 20 seconds every 2 minutes.
- **`heimdall-hibernate`**, an optional module for Hibernate ORM: SQL statements as spans of the request's trace (normalized, values never shown, timed per JDBC execution), N+1 detection (`heimdall.hibernate.n-plus-one-threshold`, 5 by default) that marks the trace and shows as a warning on the errors page, and a **Database** page with Hibernate's statistics and the statements with the most time, the slowest and the most frequent. Traces can now carry warnings; modules look at finished traces through `TraceListener`. The demo has a product catalog on in-memory H2, with an N+1 on purpose (`/catalog/slow`).
- **Deeper tracing**: `heimdall.tracing.sample-rate` (failed and slow requests always kept, endpoint stats count everything), `heimdall.traces.max-size` caps the memory traces take, `heimdall.tracing.include` traces classes outside the naming convention (class globs or annotations), every trace has a W3C trace id (OpenTelemetry's, the caller's `traceparent`, or a new one) with an optional link to the tracing backend (`heimdall.tracing.otel-link`), and REST Client calls become spans (target, method, status, time; the query string is never kept) that propagate `traceparent`.
- **One live socket** (`/heimdall/ws/live`) with channels the page subscribes to: metrics, alerts, events, traces, errors, endpoints and bean stats. The trace, endpoints, beans, errors and alerts pages and the chart markers no longer poll; new traces and events arrive in batches once a second, alerts and errors only when they change. `/heimdall/ws/metrics` stays for existing clients.
- A banner when the connection to the application is lost (the data shown stays, marked as old), and the shared loading, empty and error states on the trace, connections, Docker and thread pages.
- **Read-only access**: `heimdall.auth.read-token` opens every page but no action; actions (every write, heap dump, JFR download, audit, incident bundle) answer 403 to it and the dashboard hides their buttons. `/heimdall/api/auth/status` and `/heimdall/api/features` report the role.
- **Audit log** of actions, logins and refused attempts (`GET /heimdall/api/audit`, Runtime → audit, and the `heimdall.audit` log category). Sessions appear as a hash, never their id.
- **Incident bundle**: `GET /heimdall/api/incident` and a header button download one zip with everything Heimdall knows at that moment.
- **Alerts**: rules for heap, process CPU, blocked threads, deadlocks, connection pool usage, Kafka lag, endpoint p95 and 5xx rate over the last minute, and time in GC, each with a threshold and a duration (`heimdall.alert.<rule>.threshold|for|enabled`) and resolving at 90% of the threshold. Header badge, Alerts page, optional browser notifications, a WARN log line, a chart marker, and a webhook (`heimdall.alert.webhook.url`, JSON or Slack format) with retries.
- **Errors page**: exceptions grouped by type and the application frame that threw them, from HTTP 5xx traces, monitored bean methods and ERROR logs with an exception (one exception seen by all three counts once). Count, last minute, first and last seen, a sample stack, the message with secrets masked, and a link to the traces that failed with it.
- **Event markers** on the dashboard chart: startup (with the application version), GC pauses of 250 ms or more, new kinds of error, log levels changed, jobs paused or resumed, caches invalidated. `GET /heimdall/api/events`.
- **Diagnostics page**: live class histogram (objects and bytes per class, with what grew since the previous capture — `heimdall.features.heap-histogram`, off in prod unless set), the JVM's effective flags, collectors and command line (secrets masked; the command line only with `heimdall.features.config`), and native memory by category when the JVM runs with `-XX:NativeMemoryTracking=summary`.
- **Virtual threads** on the threads page: a full thread dump (which, unlike the regular one, sees virtual threads) with counts per executor and threads grouped by identical stack, downloadable as JSON.
- Apache License 2.0.
- Release pipeline to Maven Central: javadoc and sources jars, GPG signatures, checks before publishing (version format, tag on master, CHANGELOG section), and a manual dry run (see RELEASING.md).
- Per-method call stats for `@HeimdallMonitor` beans: calls, errors, avg/min/max time, last call and last error, with health colors on the beans page (`GET/DELETE /heimdall/api/beans/stats`, `heimdall.monitor.slow-threshold`).
- `heimdall.enabled=false` turns Heimdall off entirely: 404 under `/heimdall`, nothing traced, counted or collected.
- Optional access token (`heimdall.auth.token`): the API and the live stream need it, the dashboard shows a login and keeps an HttpOnly, SameSite=Strict session cookie, scripts send `Authorization: Bearer`. Failed logins are rate-limited.
- Feature switches under `heimdall.features.*` (`heap-dump`, `capture-bodies`, `capture-headers`), listed at `GET /heimdall/api/features`; the dashboard hides what is off.
- Dashboard pages are linkable and survive a reload (`/heimdall/#/trace`), the navigation is grouped, and keyboard focus is visible.
- **Endpoints page**: every route of the application (method + template, e.g. `GET /orders/{id}`) with requests/s and 5xx rate over the last minute, 4xx count, and avg/p50/p95/p99/max latency (`GET/DELETE /heimdall/api/endpoints/stats`). Clicking a row opens the trace list filtered to that endpoint; traces now carry their `route`.
- JVM details in every snapshot: non-heap, metaspace and each memory pool, direct/mapped buffers, classes, file descriptors, container (cgroup) limits, the top 10 threads by CPU and the allocation rate. Each garbage collection is recorded (`GET /heimdall/api/metrics/gc/events`), with longest and total GC time over the last minute.
- **Memory page** (pools, buffers, container limits, GC timeline), an off-heap card on the dashboard, new chart series (off-heap, allocation, GC time) and live top CPU threads on the threads page.
- One hour of history: every collection is also folded into a per-minute average and maximum (`heimdall.history.long-limit`, default 60 minutes), served at `/heimdall/api/metrics/history?range=1h` and shown by the chart's new 3m / 1h switch (dashed line = the minute's max).
- **Metrics page**: any Micrometer meter of the application (its own and the extensions') listed with its tags and charted live — counters per second, timers as mean/rate/max, gauges as is (`GET /heimdall/api/app-metrics`, `/heimdall/api/app-metrics/value`).
- **Profiling page** (`heimdall.features.jfr`, off in prod unless set): a CPU flame graph from JFR execution samples without an agent (click to zoom, search), virtual thread pinning events with their stacks, and JFR recordings to download for JDK Mission Control.
- **Runtime page**: live application log over WebSocket (filter by level and text, pause; Heimdall's own logs left out), logger levels changed at runtime and reset, the effective configuration with its sources (secrets and URL credentials masked) and the installed extensions, `@Scheduled` jobs with last/next run and pause/resume. Each part has its switch (`heimdall.features.logs`, `log-levels`, `config`, `scheduler-control`), off in prod unless set.
- New optional module **`heimdall-cache`**: the application's caches (`quarkus-cache`) with their size and invalidation (`heimdall.features.cache-control`).
- `heimdall.tracing.exclude-paths` (globs) keeps noisy paths out of the trace list while still counting them in the endpoint stats.
- The trace list filters by minimum duration ("slower than X ms") and by status class (2xx/3xx/4xx/5xx).
- Per-method stats gain p50/p95/p99, calls per second and the error rate of the last minute.
- `heimdall-demo` has a load generator (on in dev mode) so the dashboard has live data.

### Changed
- A method's health now follows its error rate over the last minute (`heimdall.monitor.error-rate-threshold`, default 5%) instead of turning red for good on its first error, and JAX-RS 4xx exceptions (`NotFoundException`…) no longer count as errors.
- **Heimdall is off in prod unless `heimdall.enabled=true`**, and when on in prod, heap dumps and body/header capture stay off until turned on. Dev and test mode behave as before. A warning is logged when it runs in prod without a token.
- Requests a browser sends on behalf of another site (`Sec-Fetch-Site`) are refused under `/heimdall`.
- Capturing a thread dump is now a `POST`.
- The core no longer adds endpoints to the host application: the Prometheus registry (`/q/metrics`), SmallRye Health (`/q/health`) and Heimdall's readiness check are gone. Agroal pool stats need the application's own Micrometer registry.
- Heap dumps are written to an owner-only temporary directory and deleted once downloaded.

### Fixed
- `heimdall-core` did not compile from a clean build after `heimdall-common` was split out (the `configure` overrides in `MethodStatsRegistry` and `MetricsHistory` were not public).
- Dim gray text now meets 4.5:1 contrast on both themes.
- The metrics collector logs once when it can't read the JVM, instead of failing every tick.
- `heimdall.tracing.include`: `**.` in a class glob now also matches no package at all (`com.acme.**.*Handler` matches `com.acme.PriceHandler`).
- The live log masked nothing: a password in an exception message or a connection URL reached the dashboard as logged. Messages and stack traces now get the same masking as configuration values.
- Docker container memory no longer counts the inactive page cache, matching `docker stats`.
- A heap dump that fails (one already running, unsupported JVM) shows its error instead of being saved as a `.hprof` file.
- **Security:** dashboard sessions are random ids kept on the server, with an expiry (`heimdall.auth.session-ttl`, 12h) and ended by logout. Before, the cookie was derived from the token and stayed valid until the token changed.
- **Security:** the wrong-token limit is per client address, so someone guessing can no longer lock everyone else out of the login. A startup warning flags tokens shorter than 16 characters.
- **Security:** requests could skip Heimdall's guard — and with it the token, the cross-site check and `heimdall.enabled=false` — by adding matrix parameters to the path (`/heimdall;x/api/metrics`, `/heimdall/api;x/metrics`, which JAX-RS ignores), or, in applications with `quarkus.http.root-path`, by simply using the prefixed path. The guard now sees every request and decides on the path as the REST layer matches it.
- **Security:** wrong tokens sent as `Authorization: Bearer` are now limited like wrong logins (20 per minute, then 429); before, the header allowed unlimited guessing.
- **Security:** JFR recordings leave out environment variables, system properties and JVM arguments, where secrets usually are.
- **Security:** the configuration viewer also masks names such as `*-key`, `*pass`, `*dsn`, `*pwd*`, `*private*`, and passwords inside URLs and `password="..."` settings.
- Requests from another origin are refused by the `Origin` header too when the browser sends no `Sec-Fetch-Site` (older browsers, WebSocket).
- Stopping CPU sampling no longer closes the JFR stream while holding the lock its event thread needs.
- Thread states are read in one call for all threads instead of one call per thread.
- Secrets are masked before they reach a trace: JSON, form-encoded and XML bodies, cookies, sensitive headers and query parameters, method arguments and `Heimdall.tag()` values.
- Reactive methods (`Uni`, `Multi`, `CompletionStage`) are timed until they finish, and their asynchronous failures count as errors.
- Spans that finish out of order keep the right parent.
- HikariCP detection (500 on `/connections` with `register-mbeans=true`, usage always 0%) and Kafka client totals being overwritten by per-topic beans.

## [0.1.0] - 2026-10-27

First release, published to GitHub Packages.

### Added
- Live JVM dashboard at `/heimdall/`, bundled into the `heimdall-core` jar: heap, CPU, GC, threads, JVM info and a 3-minute metrics history over WebSocket.
- Request and method tracing with a span waterfall, request/response bodies and tags.
- CDI bean dependency graph.
- Connection pool and messaging detection: Agroal, HikariCP, Kafka, Redis, RabbitMQ.
- Thread dumps with history and comparison, heap dumps, and exports (CSV/JSON, jstack-style text).
- Optional `heimdall-docker` module for Docker container monitoring.
