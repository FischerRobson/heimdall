# Heimdall

[![Maven Central](https://img.shields.io/maven-central/v/io.github.fischerrobson/heimdall-core)](https://central.sonatype.com/artifact/io.github.fischerrobson/heimdall-core)

> *In Norse mythology, Heimdall is the all-seeing guardian of the Bifrost — watching over the nine realms with perfect sight, never sleeping, missing nothing.*

Heimdall is a real-time JVM monitoring dashboard for Quarkus applications. Add it to your project and instantly get a live view of your application's memory, CPU, garbage collection, threads, bean dependency graph, connection pools, and Docker containers — all in a single, beautiful dashboard.

---

## How it works

Heimdall runs **inside your JVM process**. When added as a dependency, it shares the same JVM as your application and reads metrics directly from the JVM's built-in management APIs — no agents, no sidecars, no external processes.

```
Your Application JVM
  ├── Your application code
  └── Heimdall
        ├── Reads JVM metrics via ManagementFactory MXBeans
        ├── Collects a snapshot every 3 seconds
        ├── Serves REST API at /heimdall/api/*
        └── Serves the dashboard UI at /heimdall
```

The dashboard is a React SPA bundled directly into the Heimdall JAR and served as static resources. No separate frontend server required.

---

## Project structure

Heimdall is organized as a Maven multi-module project:

```
heimdall/
├── heimdall-quarkus/     ← the Quarkus extension: heimdall-core + build-time work, Dev UI card, native
├── heimdall-quarkus-deployment/ ← its build-time part
├── heimdall-quarkus-it/  ← tests the extension in an application, in JVM and native mode
├── heimdall-common/      ← framework-free code shared by core, standalone and the Spring starter (and the bundled dashboard)
├── heimdall-spring-boot-starter/ ← Heimdall for Spring Boot (Spring MVC)
├── heimdall-core/        ← library — JVM monitoring, tracing, REST endpoints + the bundled dashboard
├── heimdall-docker/      ← optional library — Docker container monitoring
├── heimdall-cache/       ← optional library — the application's caches (quarkus-cache)
├── heimdall-hibernate/   ← optional library — SQL in traces, N+1, Database page (Hibernate ORM)
├── heimdall-health/      ← optional library — the application's health checks (SmallRye Health)
├── heimdall-kubernetes/  ← optional library — instance discovery by label and pod details
├── heimdall-standalone/  ← the dashboard for any JVM, over JMX (an application, not a library)
├── heimdall-desktop/     ← Heimdall Desktop: the standalone as an app, with its own Java runtime
├── heimdall-ui/          ← React + Vite dashboard (packaged into the heimdall-core jar)
└── heimdall-demo/        ← example host application, used to develop and try Heimdall
```

### heimdall-quarkus

The recommended dependency: Heimdall as a Quarkus extension. It brings `heimdall-core` and does part of the work while the application builds:

- the route templates of the endpoints page and the CDI bean graph come from the build's index and Arc's own resolution, not from reflection at runtime;
- `heimdall.tracing.include` (class globs, `@annotations`) binds the tracing interceptor to matching classes that have no `@HeimdallMonitor`. That binding is decided at build time, so changing the property later can only narrow it;
- a **Dev UI card** in dev mode, with links to the dashboard, the endpoints and the beans, and their counts;
- what a **native image** needs: reflection on Heimdall's classes and its resources. In a native image JFR and the heap dump are unavailable, and `/heimdall/api/features` says so.

`heimdall-core` alone keeps working exactly as before.

### heimdall-spring-boot-starter

For a Spring Boot 4 application (Spring MVC): add the starter and set `heimdall.enabled=true` (it is off unless set, because it shows the JVM's internals). Requests, traces and endpoint stats come from a servlet filter; method stats and spans from an aspect (add `spring-boot-starter-aspectj`) on the application's own beans (`heimdall.tracing.packages` to change which); the bean graph from the `ApplicationContext`. Set `heimdall.auth.token` (and `heimdall.auth.read-token`) to protect `/heimdall`. Pages Spring has no data for yet are hidden.

```xml
<dependency>
    <groupId>io.github.fischerrobson</groupId>
    <artifactId>heimdall-spring-boot-starter</artifactId>
    <version>VERSION</version>
</dependency>
```

### heimdall-core

The library applications add as a dependency. Contains all JVM metric collection, request/method tracing, REST endpoints, CDI bean graph, connection detection, metrics history — and the built dashboard, which the build places in `META-INF/resources/heimdall` so the host application serves it at `/heimdall/`. All classes live under `com.fischer.heimdall.*`.

It ships no `application.properties`: every `heimdall.*` setting has a default, and nothing in the jar changes the host application's configuration.

### heimdall-docker

An optional library that adds Docker container monitoring. Add it next to `heimdall-core` and its endpoints are registered automatically; leave it out if you don't need it.

### heimdall-cache

An optional library that lists the application's caches (`quarkus-cache`) on the runtime page, with their size and an invalidate button. It brings `quarkus-cache` and `heimdall-core` with it.

### heimdall-hibernate

An optional library for applications on Hibernate ORM (`quarkus-hibernate-orm`):

- every SQL statement becomes a span of the request's trace, normalized: bound parameters show as `?` and literals written into the SQL are replaced, so values never appear;
- an **N+1** (the same select `heimdall.hibernate.n-plus-one-threshold` times or more in one request, 5 by default) marks the trace and shows as a warning on the errors page, grouped by endpoint and statement;
- the **Database** page shows Hibernate's statistics (queries, entities loaded and fetched, second-level cache, transactions) and the statements that took the most time, the slowest and the most frequent.

It turns on `quarkus.hibernate-orm.statistics` and times each JDBC execution with a session event listener. Quarkus has no supported key for that listener, so at start it logs that the persistence unit "sets unsupported properties": that warning is expected. The default persistence unit only.

### heimdall-health

An optional library that shows the application's SmallRye Health checks (liveness, readiness, startup, wellness) on a **Checks** page: status, the data each check reports (secrets masked like on the config page) and the history of status changes. A change is a marker on the dashboard chart, and a DOWN check fires the `health-down` alert (`heimdall.alert.health-down.*`). Checks are read every `heimdall.health.interval` (10s). It brings `quarkus-smallrye-health`, and with it `/q/health`.

### Several instances: the hub

Any Heimdall can watch other instances and put them side by side on an **Instances** page (heap, CPU, req/s, the slowest endpoint's p95, 5xx rate, firing alerts, uptime, version; the worst of each column highlighted). The header gets a selector that opens each instance's own dashboard.

```properties
heimdall.hub.instances=orders=http://orders:8080,billing=http://billing:8080
# sent as a Bearer token to each of them; a read token is enough, the hub only reads
heimdall.hub.token=their-read-token
```

The hub only reads a fixed set of endpoints (`metrics`, `endpoints/stats`, `alerts`, `health`) from each instance; it never forwards arbitrary requests. An instance that refuses the token shows as `unauthorized`, one that can't be reached as `down`.

### heimdall-kubernetes

An optional library for applications on Kubernetes (it brings `quarkus-kubernetes-client`):

- `heimdall.kubernetes.selector` (e.g. `app.kubernetes.io/part-of=shop`) makes the matching running pods hub instances, at `heimdall.kubernetes.scheme://<pod ip>:heimdall.kubernetes.port` (http, 8080), with `heimdall.hub.token`;
- a **Kubernetes** page shows those pods (or just this application's own pod, without a selector): phase, node, restarts, each container's requests and limits, how its previous run ended (`OOMKilled (exit 137)`), its probes, and the pod's recent events;
- `heimdall.kubernetes.namespace` when not the pod's own.

The service account needs `get` and `list` on `pods` (and on `events` for the events) in that namespace:

```yaml
apiVersion: rbac.authorization.k8s.io/v1
kind: Role
metadata: { name: heimdall }
rules:
  - apiGroups: [""]
    resources: [pods, events]
    verbs: [get, list]
```

### heimdall-standalone

The dashboard for a JVM you can't (or don't want to) add Heimdall to: a separate application that reads the target over JMX.

```bash
./mvnw install -pl heimdall-standalone -am -DskipTests
java -Dheimdall.standalone.target=12345 -jar heimdall-standalone/target/heimdall-standalone-*-runner.jar
# then http://localhost:9090/heimdall/
```

`heimdall.standalone.target` is a pid on this machine (reached through the Attach API, same user; nothing to set on the target), `host:port` of a JVM started with `-Dcom.sun.management.jmxremote.port=...`, or a full `service:jmx:...` URL; `heimdall.standalone.username` and `.password` when the target asks for them. Without a target, the dashboard opens on **JVMs**, the list of local JVMs (`GET /heimdall/api/standalone/jvms`), where an admin picks one (`POST` with `{"pid": ...}`; only pids of this machine: a host or JMX URL comes from configuration only). A target that runs Heimdall itself registers the MBean `com.fischer.heimdall:type=Dashboard`, and the page links to its own, complete dashboard. A lost target is retried every 5 seconds.

What it shows: the dashboard (memory, CPU, threads, GC events), memory pools, thread dumps, diagnostics (class histogram, VM flags, native memory) and the alerts on those. What only Heimdall inside the JVM can see (requests and traces, endpoint and method stats, errors, beans, logs and configuration, JFR, heap dumps and virtual thread dumps, which are files on the target's machine) is hidden. The header shows which JVM is being read. Like any prod-mode Heimdall, set `heimdall.auth.token`; sensitive features (e.g. `heimdall.features.heap-histogram`) stay off until turned on.

Inside Heimdall, everything reads the JVM through `JvmSource`: `LocalJvmSource` (the platform MXBeans) by default, `RemoteJvmSource` (MXBean proxies over a JMX connection) in the standalone app.

### heimdall-desktop

**Heimdall Desktop** packages the standalone with a `jlink` runtime into an Electron app: it starts it on `127.0.0.1` with a token of its own and opens on the list of local JVMs. Installers for Linux, Windows and macOS are attached to each release. See [heimdall-desktop/README.md](heimdall-desktop/README.md).

### heimdall-ui

The React + Vite dashboard. `./mvnw install` builds it (through `frontend-maven-plugin`, which downloads its own Node) and packages it into the `heimdall-core` jar. During development it can also run on its own at `http://localhost:5173/heimdall/`, proxying API calls to Quarkus on port 8080.

### heimdall-demo

A small Quarkus application (an in-memory orders API, plus a product catalog on in-memory H2 for `heimdall-hibernate`) that depends on Heimdall exactly like a real project would. It is what you run while developing Heimdall, and it holds the dev-only settings (CORS for the Vite dev server, Swagger UI).

---

## What it measures

### Heap Memory
Reads from `MemoryMXBean`:

| Metric | Description |
|---|---|
| In Usage | Currently used heap in MB |
| Committed | Memory currently reserved by the JVM |
| Max Allowed | Maximum heap size configured |
| Initial | Heap size requested at JVM startup |
| Usage % | Percentage of max heap currently in use |

### Garbage Collection
Reads from `GarbageCollectorMXBeans` — one entry per active collector:

| Metric | Description |
|---|---|
| Name | Collector name (e.g. G1 Young Generation) |
| Collection Count | Total collections since JVM start |
| Collection Time | Total time spent in GC in milliseconds |

### Threads
Reads from `ThreadMXBean` with per-thread state inspection:

| Metric | Description |
|---|---|
| Active | Current live thread count |
| Blocked | Threads waiting on a monitor lock |
| Waiting | Threads waiting indefinitely |
| Timed Waiting | Threads waiting with a timeout |
| Peak | Highest thread count since JVM start |

Full thread dumps are also available on demand — every live thread's state, stack trace, held/awaited locks, and any detected deadlocks, captured via `ThreadMXBean.dumpAllThreads()`.

### CPU & System
Reads from `com.sun.management.OperatingSystemMXBean`:

| Metric | Description |
|---|---|
| Process CPU Load | CPU used by this JVM process (%) |
| System CPU Load | Total CPU used across the machine (%) |
| Available Processors | Number of CPU cores |
| Total Memory | Total physical RAM in MB |

### JVM Info
Reads from `RuntimeMXBean` and system properties:

| Metric | Description |
|---|---|
| Uptime | Time since JVM started (formatted) |
| PID | Process ID |
| JVM Name | JVM implementation name |
| Java Version | Java runtime version |

### Bean Dependency Graph
Reads from CDI's `BeanManager` to build a live graph of your application's beans and their dependencies:

- Every CDI bean as a node, colored by scope
- Dependency edges built from injection points
- Supports `@Inject` field injection, constructor injection, and Lombok's `@RequiredArgsConstructor` pattern
- Focus mode — click any bean to highlight its direct dependencies and dependents
- Search and scope filtering to navigate large applications

### Connection Pool Monitoring
Auto-detects and monitors connection pools via JMX and CDI:

| Technology | Detection Method | Metrics |
|---|---|---|
| Agroal (Quarkus datasources) | Micrometer gauges (`quarkus.datasource.metrics.enabled=true`) | active, idle, pending, max used, leaks, usage % |
| HikariCP | JMX MBeans | active, idle, total, pending, usage % |
| Kafka Consumer | JMX MBeans | records lag, fetch rate, commit rate, partitions |
| Kafka Producer | JMX MBeans | send rate, error rate, latency avg/max |
| Redis | JMX, or a `PING` to `quarkus.redis.hosts` | pool size, active, idle connections; UP/DOWN from the ping |
| RabbitMQ | JMX, management API, or the AMQP port | published, consumed, failed messages, connections; UP/DOWN from the broker |

### Docker Container Monitoring
Connects to the Docker socket and monitors all running containers:

| Metric | Description |
|---|---|
| Name | Container name |
| Image | Docker image and tag |
| Role | Container role (server, agent, loadbalancer) |
| Cluster | Cluster name from labels |
| CPU % | Container CPU usage percentage |
| Memory | Used / limit and percentage |
| Network I/O | Bytes in and out |
| Block I/O | Disk read and write |

Containers are grouped by cluster and color-coded by role. Provided by the optional `heimdall-docker` module.

### Off-heap, process and container
| Metric | Source |
|---|---|
| Non-heap, metaspace and every memory pool (eden, survivor, old, code cache) | `MemoryPoolMXBean` |
| Direct and mapped buffers (where Netty and Vert.x keep I/O memory) | `BufferPoolMXBean` |
| Classes loaded / unloaded, open and max file descriptors | `ClassLoadingMXBean`, `UnixOperatingSystemMXBean` |
| Container memory and CPU limits | cgroup v2 / v1 files (nothing outside a container with limits) |
| Top 10 threads by CPU since the previous snapshot | `ThreadMXBean.getThreadCpuTime` |
| Allocation rate (MB/s) | `ThreadMXBean.getTotalThreadAllocatedBytes` |
| Each garbage collection (collector, cause, duration, heap before/after; last 200) | GC notifications |

### Metrics History
Every 3 seconds Heimdall captures a full metrics snapshot and keeps the last 60 readings in memory. The dashboard plots these as live area charts with a switchable metric selector, giving you a rolling 3-minute window of your application's behavior.

---

## Dashboard

The Heimdall dashboard provides:

- **Live metric cards** — memory, CPU, threads, GC, off-heap memory, file descriptors and container limits at a glance
- **Memory page** — every pool and buffer, container limits, and a timeline of the last garbage collections
- **Top CPU threads** — on the threads page, live
- **JVM status bar** — uptime, PID, Java version, JVM name always visible in the header
- **Interactive history chart** — switch between memory, CPU, threads, and GC to see trends
- **Endpoints** — every route of your application with requests/s, error rate, 4xx count and p50/p95/p99 latency; click a row for its traces
- **Bean dependency graph** — visualize your CDI bean tree with focus, search, and scope filters
- **Connection panel** — auto-detected connection pools with live stats
- **Access and audit** — an optional read-only token next to the admin one; every action, login and refused attempt is audited (Runtime → audit, and the `heimdall.audit` log category); a one-click **incident bundle** zips metrics, a thread dump, traces, endpoint and method stats, errors, alerts, events, the JVM setup, and the log and masked config when those features are on
- **Alerts** — heap, CPU, blocked threads, deadlocks, pool usage, Kafka lag, endpoint p95 and 5xx rate, time in GC; a badge in the header, an Alerts page, browser notifications and a JSON or Slack webhook
- **Errors page** — exceptions grouped by type and the application frame that threw them (5xx traces, monitored methods, ERROR logs), with counts, a sample stack and links to the failing traces; deploys, long GC pauses and manual changes appear as markers on the dashboard chart
- **Diagnostics page** — live class histogram with growth between captures (`heimdall.features.heap-histogram`), JVM flags and collectors, native memory by category (with `-XX:NativeMemoryTracking=summary`); the threads page also captures a full dump that includes virtual threads
- **Metrics page** — any Micrometer meter of the application, picked from a filterable list and charted live (counters per second, timer mean/rate/max, gauges); needs a Micrometer registry in the application
- **Profiling page** — CPU flame graph sampled with JFR (no agent), virtual thread pinning events, and JFR recordings to download (`heimdall.features.jfr`)
- **Runtime page** — the live application log (filter by level and text, pause), logger levels changed at runtime, the effective configuration with secrets masked and the installed extensions, `@Scheduled` jobs with last/next run and pause/resume, and caches with invalidation (`heimdall-cache`)
- **Docker page** — full-page container dashboard grouped by cluster
- **Bifrost loader** — animated loading screen while connecting to the JVM
- **Auto-refresh** — all data updates every 3 seconds automatically

---

## Getting started

### Requirements

- Java 21+
- A Quarkus 3.x application (built with Maven)

Node is **not** required — the Maven build downloads its own copy to build the dashboard.

### Adding Heimdall to your project

> Step-by-step guide with a test checklist (in Portuguese): [TESTING.md](TESTING.md)

Heimdall is on Maven Central — add it to your application's `pom.xml` (the latest version is on the badge above; releases and their notes are on [GitHub Releases](https://github.com/FischerRobson/heimdall/releases)):

```xml
<!-- the Quarkus extension (heimdall-core works too, without the build-time extras) -->
<dependency>
    <groupId>io.github.fischerrobson</groupId>
    <artifactId>heimdall-quarkus</artifactId>
    <version>X.Y.Z</version>
</dependency>

<!-- optional: Docker container monitoring -->
<dependency>
    <groupId>io.github.fischerrobson</groupId>
    <artifactId>heimdall-docker</artifactId>
    <version>X.Y.Z</version>
</dependency>

<!-- optional: the application's caches (quarkus-cache) on the runtime page -->
<dependency>
    <groupId>io.github.fischerrobson</groupId>
    <artifactId>heimdall-cache</artifactId>
    <version>X.Y.Z</version>
</dependency>

<!-- optional: the application's health checks, their history and an alert (SmallRye Health) -->
<dependency>
    <groupId>io.github.fischerrobson</groupId>
    <artifactId>heimdall-health</artifactId>
    <version>X.Y.Z</version>
</dependency>

<!-- optional: SQL in traces, N+1 detection and the Database page (Hibernate ORM) -->
<dependency>
    <groupId>io.github.fischerrobson</groupId>
    <artifactId>heimdall-hibernate</artifactId>
    <version>X.Y.Z</version>
</dependency>
```

To use the latest unreleased code instead, install it into your local Maven repository and use version `1.0.0-SNAPSHOT`:

```bash
git clone git@github.com:FischerRobson/heimdall.git
cd heimdall
./mvnw clean install -DskipTests
```

Start your application (`./mvnw quarkus:dev`) and open **`http://localhost:8080/heimdall/`** (with the trailing slash).

To see your own methods as spans in the trace waterfall, annotate the classes with `@HeimdallMonitor`:

```java
import com.fischer.heimdall.tracing.HeimdallMonitor;

@HeimdallMonitor
@ApplicationScoped
public class OrderService { ... }
```

Every HTTP request to your application is traced either way, with a W3C trace id (OpenTelemetry's when the app uses it, else the caller's `traceparent`, else a new one); calls made with the REST Client become spans and carry `traceparent` on; the annotation adds the method-level spans (classes named `*Resource`, `*Controller`, `*Service`, `*Repository` or `*Dao`, or in the packages listed in `heimdall.tracing.packages`). `Heimdall.tag("orderId", id)` attaches business context to the current span.

**What comes with the dependency:** Quarkus REST + Jackson, WebSockets Next, Scheduler and the Micrometer API. No endpoint is added outside `/heimdall` (no `/q/metrics`, no `/q/health`). Agroal pool stats need `quarkus.datasource.metrics.enabled=true` and a Micrometer registry in your application (e.g. `quarkus-micrometer-registry-prometheus`).

> **Off in prod by default.** Heimdall runs in dev and test mode; in prod (a packaged jar) `/heimdall` answers 404 and nothing is collected unless you set `heimdall.enabled=true`. When you do, also set `heimdall.auth.token` to a long random value (`openssl rand -hex 32`): the dashboard then asks for it once and keeps an HttpOnly session cookie, and scripts send `Authorization: Bearer <token>`. A session lasts `heimdall.auth.session-ttl` (12h by default), ends on logout, and all of them end when the application restarts. Sensitive features (heap dumps, request/response bodies and headers in traces, logs, configuration, JFR, runtime controls) stay off in prod until turned on one by one under `heimdall.features.*`. Wrong tokens are limited to 20 a minute per client address (behind a reverse proxy, enable `quarkus.http.proxy.proxy-address-forwarding` so the real address is used). JFR recordings leave out environment variables, system properties and JVM arguments; a heap dump, though, holds everything in memory — treat the file as a secret.

> **Using the application's sign-in.** With `heimdall.auth.mode=quarkus-security`, Heimdall uses whatever authentication the application already has (`quarkus-oidc`, form or basic auth with `quarkus-elytron-security-*`, ...) instead of tokens. A user with a role from `heimdall.auth.roles.admin` (`heimdall-admin` by default; a comma-separated list) is admin, one with a role from `heimdall.auth.roles.read` is read-only, anyone else gets 403, and the audit log records the user's name. The dashboard's page itself stays public, so to send browsers to the application's login (an OIDC redirect, a login form), protect it too, e.g. `quarkus.http.auth.permission.heimdall.paths=/heimdall/*` with `quarkus.http.auth.permission.heimdall.policy=authenticated`. Without any authentication mechanism in the application, Heimdall logs an error at start and its API answers 500.
>
> What it does protect: secrets are masked before anything is stored (the `Authorization` scheme only, cookie values, and any header, query parameter, argument or JSON/form/XML field whose name looks like a secret, e.g. `password`, `access_token`, `X-Api-Key`), and browsers can't reach `/heimdall` on behalf of another site (`Sec-Fetch-Site` must be `same-origin` or absent), so a web page can't trigger a heap dump or read the metrics stream.

### Developing Heimdall

```bash
./mvnw clean install -DskipTests     # builds all modules, including the dashboard
cd heimdall-demo
../mvnw quarkus:dev                  # demo app with Heimdall embedded
```

- Dashboard: `http://localhost:8080/heimdall/`
- In dev mode a load generator keeps calling the demo endpoints (`%dev.demo.load.enabled=true`), so the dashboard always has data
- Demo endpoints to generate traces: `GET /orders`, `GET /orders/1`, `POST /orders`, `GET /orders/report` (slow), `GET /orders/fail` (error) — or use the Swagger UI at `http://localhost:8080/q/swagger-ui`

For hot reload on the dashboard, `./start.sh` runs the demo app and the Vite dev server together; open `http://localhost:5173/heimdall/`. To skip the UI build in Maven and reuse an existing `heimdall-ui/dist`, pass `-Dskip.npm -Dskip.installnodenpm`.

### Optional configuration

```properties
# on in dev/test, off in prod when not set. false: /heimdall answers 404, nothing is
# traced or collected
heimdall.enabled=true
# when set, the API and the live stream need this token (the dashboard asks for it)
heimdall.auth.token=change-me
heimdall.auth.session-ttl=12h
# optional second token: every page, but no action (heap dump, GC, thread dump, log levels,
# jobs, caches, profiling, clearing stats, the incident bundle and the audit log need the token above)
heimdall.auth.read-token=another-long-random-value
# or: the application's own sign-in (OIDC, form, basic...) instead of tokens; its roles
# map to Heimdall's, and the audit log names the user
heimdall.auth.mode=quarkus-security
heimdall.auth.roles.admin=heimdall-admin
heimdall.auth.roles.read=heimdall-read
# sensitive features: on in dev/test, off in prod when not set
heimdall.features.heap-dump=true
heimdall.features.capture-bodies=true
heimdall.features.capture-headers=true
heimdall.features.logs=true
heimdall.features.log-levels=true
heimdall.features.config=true
heimdall.features.scheduler-control=true
heimdall.features.cache-control=true
heimdall.features.jfr=true
heimdall.features.heap-histogram=true
# how often metrics are collected
heimdall.scheduler.interval=3s
# metric snapshots / request traces kept in memory
heimdall.history.limit=60
# minutes kept in the per-minute history (the chart's 1h view)
heimdall.history.long-limit=60
heimdall.traces.limit=100
# stack frames per thread, and thread dumps kept for comparison
heimdall.threaddump.max-depth=100
heimdall.threaddump.history-limit=10
# per-method stats on the beans page: methods averaging above this (ms) show as slow
heimdall.monitor.slow-threshold=500
# ...and methods failing more than this % of their calls in the last minute, as error
heimdall.monitor.error-rate-threshold=5
# restrict method tracing to these packages (comma-separated)
heimdall.tracing.packages=com.example
# paths not to trace (globs: * within a segment, ** across); still counted in endpoint stats
heimdall.tracing.exclude-paths=/health,/static/**
# keep this share of traces (0-1); failed and slow ones (slow-threshold) always; stats count all
heimdall.tracing.sample-rate=0.2
# memory for kept traces, besides heimdall.traces.limit
heimdall.traces.max-size=16M
# more classes to trace than the name convention: class globs (** spans packages, none
# included) and @annotations. With heimdall-quarkus this also binds the interceptor to
# classes without @HeimdallMonitor (decided at build time); with heimdall-core alone it
# only applies to @HeimdallMonitor classes
heimdall.tracing.include=com.acme.**.*Handler,@com.acme.Traced
# link from a trace to your tracing backend (the trace id is OpenTelemetry's when the app uses it)
heimdall.tracing.otel-link=https://jaeger.example/trace/{traceId}
```

#### Alerts

Every rule is on by default; it fires after its value stays above the threshold for the
duration (`for`) and resolves at 90% of the threshold. Fired and resolved alerts show in
the header, on the Alerts page, as chart markers, in the log (WARN) and, when set, on a
webhook.

```properties
heimdall.alert.enabled=true
# rule              default threshold   default for
# heap              90 (% of max heap)  1m
# cpu               90 (% process CPU)  2m
# blocked-threads   10                  1m
# deadlock          0 (any)             0s
# pool              90 (% of max)       1m   Agroal / HikariCP, checked every 30 s
# kafka-lag         1000 (records)      2m
# endpoint-p95      1000 (ms, last min) 2m   with at least 10 calls in the minute
# endpoint-errors   5 (% 5xx, last min) 1m   with at least 10 calls in the minute
# gc-time           10 (% of the minute) 1m
heimdall.alert.heap.threshold=85
heimdall.alert.heap.for=2m
heimdall.alert.kafka-lag.enabled=false
# POSTed on fire and resolve, retried with backoff; json (Heimdall's payload) or slack
heimdall.alert.webhook.url=https://hooks.slack.com/services/...
heimdall.alert.webhook.format=slack
```

---

## API reference

| Method | Endpoint | Description |
|---|---|---|
| GET | `/heimdall/api/metrics` | Current JVM snapshot |
| GET | `/heimdall/api/metrics/history` | Every snapshot of the last minutes; `?range=1h` for one average/max entry per minute |
| POST | `/heimdall/api/metrics/gc` | Trigger a garbage collection |
| GET | `/heimdall/api/metrics/gc/events` | The last garbage collections (up to 200), most recent first |
| GET | `/heimdall/api/metrics/heapdump?live=true` | Download a `.hprof` heap dump (pauses the JVM — dev/staging only) |
| GET | `/heimdall/api/beans/graph` | CDI bean dependency graph |
| GET | `/heimdall/api/beans/stats` | Per-method call stats of `@HeimdallMonitor` beans (calls, errors, avg/min/max, p50/p95/p99, last-minute rate and error %, health) |
| DELETE | `/heimdall/api/beans/stats` | Reset the per-method stats |
| GET | `/heimdall/api/endpoints/stats` | Per-endpoint request stats (route template, req/s, 4xx/5xx, error %, avg, p50/p95/p99, max) |
| DELETE | `/heimdall/api/endpoints/stats` | Reset the per-endpoint stats |
| GET | `/heimdall/api/logs/recent` | The last 1000 application log records (live: WebSocket `/heimdall/ws/logs`) |
| GET | `/heimdall/api/logs/loggers` | Every logger with its own and effective level |
| PUT / DELETE | `/heimdall/api/logs/loggers/{name}` | Set a logger's level (`{"level":"DEBUG"}`; `ROOT` for the root) / put the previous one back |
| GET | `/heimdall/api/config` | Effective configuration (name, value, source, ordinal; secrets masked) and installed extensions |
| GET | `/heimdall/api/scheduler/jobs` | Scheduled jobs with last/next run and paused state |
| POST | `/heimdall/api/scheduler/jobs/{id}/pause` · `/resume` | Pause or resume a job |
| GET | `/heimdall/api/cache` | Caches and their size (`heimdall-cache`) |
| GET | `/heimdall/api/checks` | The application's health checks and their changes; `?refresh=true` reads them now (`heimdall-health`) |
| GET / DELETE | `/heimdall/api/database` | Hibernate statistics and the top statements (`?top=20`); DELETE clears both (`heimdall-hibernate`) |
| DELETE | `/heimdall/api/cache/{name}` · `/heimdall/api/cache` | Invalidate one cache / all of them |
| GET | `/heimdall/api/audit` | Actions, logins and refused attempts, newest first (admin) |
| GET | `/heimdall/api/incident` | Incident bundle, a zip (admin) |
| GET | `/heimdall/api/alerts` | Active alerts, history and rules (`DELETE /alerts/history` clears the history) |
| GET · DELETE | `/heimdall/api/errors` | Errors grouped by type and location / clear them |
| GET | `/heimdall/api/events?since=<ms>` | Startup, long GC pauses, new errors, log level, job and cache changes |
| POST | `/heimdall/api/diagnostics/histogram?live=false&top=200` | Objects and bytes per class (`live=true` runs a full GC first) |
| GET | `/heimdall/api/diagnostics/vm` | JVM flags in effect, collectors, processors, max heap, command line (masked; with `config`) |
| GET | `/heimdall/api/diagnostics/native-memory` | Native memory by category (needs `-XX:NativeMemoryTracking=summary`) |
| POST | `/heimdall/api/diagnostics/virtual-threads` · `/download` | Full thread dump with virtual threads: summary grouped by stack / the JSON file |
| GET | `/heimdall/api/app-metrics` | The application's Micrometer meters (name, type, unit, tags) |
| GET | `/heimdall/api/app-metrics/value?name=…&tag=key:value` | A meter's current values (times in ms; counts and totals cumulative) |
| GET | `/heimdall/api/profiling/status` | Sampling and recording state |
| POST | `/heimdall/api/profiling/sampling/start` · `/stop` | Start/stop CPU sampling (stops by itself after 5 idle minutes) |
| GET / DELETE | `/heimdall/api/profiling/flamegraph` · `/heimdall/api/profiling/sampling` | The sampled call tree `{name, value, children}` / clear it |
| GET | `/heimdall/api/profiling/pinned` | Virtual thread pinning events (≥ 20 ms) |
| POST | `/heimdall/api/profiling/recording/start?seconds=60` · `/stop` | Start/stop a JFR recording (max 10 min) |
| GET | `/heimdall/api/profiling/recording/download` | The recording as `.jfr` (stopped and discarded once downloaded) |
| GET | `/heimdall/api/features` | Which features are on |
| GET | `/heimdall/api/connections` | Detected connection pools |
| GET | `/heimdall/api/hub` | The watched instances side by side (`heimdall.hub.instances`, `heimdall-kubernetes`) |
| GET | `/heimdall/api/kubernetes/pods` | The watched pods: limits, restarts, last termination, probes, events (`heimdall-kubernetes`) |
| POST | `/heimdall/api/standalone/jvms` | Standalone: watch another local JVM, `{"pid": "12345"}` (admin) |
| GET | `/heimdall/api/source` | The JVM being shown: `local`, name, whether it can be reached, pid, VM |
| GET | `/heimdall/api/traces/settings` | Sample rate, the OpenTelemetry link template, whether OpenTelemetry is there, bytes held |
| GET | `/heimdall/api/traces` | Recent request traces (Heimdall's own requests excluded) |
| GET | `/heimdall/api/traces/errors` | Traces with status ≥ 400 |
| GET | `/heimdall/api/traces/method/{method}` | Traces for one HTTP method |
| GET | `/heimdall/api/docker/containers` | Running Docker containers |
| GET | `/heimdall/api/docker/host` | Docker host info (503 if the daemon is unreachable) |
| GET | `/heimdall/api/health` | Heimdall agent health |
| GET | `/heimdall/api/alerts` | Active alerts *(coming soon)* |
| POST | `/heimdall/api/threads/dump` | Capture a thread dump (also stored in history) |
| GET | `/heimdall/api/threads/dumps` | Stored thread dumps, newest first (summaries) |
| GET | `/heimdall/api/threads/dumps/{id}` | One stored thread dump |
| WS | `/heimdall/ws/live` | Everything live on one socket: send `{"subscribe": ["metrics", "alerts", "events", "traces", "errors", "endpoints", "beans"]}` (any subset; each message replaces the set) and get `{channel, initial, data}`: each channel's state, then its updates |
| WS | `/heimdall/ws/metrics` | Live metric snapshots only (history on connect, then one per interval); kept for existing clients |

Heimdall's routes carry the `/heimdall/api` prefix themselves — it does not set `quarkus.rest.path`, so the host application's endpoints keep their own paths.

---

## Roadmap

Done: dashboard and JVM metrics, request/method tracing, endpoint stats, alerts, runtime controls, JFR, the Quarkus extension (native, Dev UI), `heimdall-hibernate`, `heimdall-health`, sign-in with the application's security, `heimdall-standalone`, the multi-instance hub with `heimdall-kubernetes`, and Heimdall Desktop. The detailed plan is in [PLANO.md](PLANO.md).

Still to do:

- **Spring Boot starter** (`heimdall-spring-boot-starter`, in progress) — the same dashboard for Spring MVC applications: a servlet filter for traces and endpoint stats, an aspect for method stats, the bean graph from the `ApplicationContext`, Actuator for health. The framework-free part already lives in `heimdall-common`; the starter's API controller, auto-configuration and tests are missing.
- **Finishing** — light theme, keyboard and contrast accessibility on charts and the flame graph, Agroal metric names checked against a real datasource, missing tests (exception mappers per resource, Redis/RabbitMQ detection through CDI).
- **Later** — signed desktop installers and auto-update; live data from the selected instance inside the hub.

---

## Architecture

```
heimdall-core/src/main/java/com/fischer/heimdall/
├── metrics/       MetricsService (JVM MXBeans), MetricsResource, MetricsSocket (WebSocket),
│                  HeapDumpService
├── collectors/    MetricsCollector — scheduled snapshot every heimdall.scheduler.interval
├── history/       MetricsHistory — rolling snapshot buffer
├── tracing/       TraceFilter (per request), HeimdallInterceptor (@HeimdallMonitor spans),
│                  TraceContext, TraceRegistry, Heimdall.tag() API
├── beans/         BeansService — CDI bean dependency graph
├── connections/   ConnectionsService + detect/ (Agroal, HikariCP, Kafka, Redis, RabbitMQ)
├── threads/       ThreadDumpService, ThreadDumpHistory
├── health/        /heimdall/api/health — Heimdall's own status and version
└── exceptions/, utils/

heimdall-docker/src/main/java/com/fischer/heimdall/docker/
└── DockerService (docker-java), DockerResource

heimdall-ui/src/
├── pages/         dashboard, docker, beans, trace, connections, threads (lazy-loaded)
├── components/    metric cards, MetricsChart, CopyButton, BifrostLoader
└── utils/         client-side export (CSV/JSON)

heimdall-demo/src/main/java/com/example/demo/orders/
└── OrderResource → OrderService → OrderRepository (in-memory, with artificial latency)
```

---

## Why Heimdall?

Most JVM monitoring solutions require external infrastructure — a Prometheus server, a Grafana instance, an APM agent. Heimdall is different: it lives inside your application, requires zero external dependencies, and gives you meaningful insight with a single dependency addition.

It is especially useful for:
- Development and debugging — understand what your app is doing right now
- Staging environments — catch memory leaks and thread issues before production
- Small teams — get observability without DevOps infrastructure
- Containerized workloads — monitor JVM internals and Docker containers from the same dashboard

---

## Contributing

Heimdall is in active development. Contributions, issues, and feature requests are welcome.

---

## License

MIT