package com.fischer.heimdall.incident;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fischer.heimdall.alerts.AlertService;
import com.fischer.heimdall.beans.MethodStatsRegistry;
import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.diagnostics.DiagnosticsService;
import com.fischer.heimdall.endpoints.EndpointStatsRegistry;
import com.fischer.heimdall.errors.ErrorRegistry;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.health.HeimdallVersion;
import com.fischer.heimdall.history.MetricsHistory;
import com.fischer.heimdall.runtime.ConfigResource;
import com.fischer.heimdall.runtime.LogCapture;
import com.fischer.heimdall.threads.ThreadDumpService;
import com.fischer.heimdall.tracing.TraceRegistry;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Everything Heimdall knows right now, in one zip to attach to an incident: metrics,
 * a thread dump, traces, endpoint and method stats, errors, alerts, events, the JVM
 * setup, and the log and configuration when their features are on. Admin only (see
 * HeimdallGuard). Each part is taken on its own: one failing leaves a note in the zip
 * instead of failing the download.
 */
@Path("/heimdall/api/incident")
@RequiredArgsConstructor
public class IncidentResource {

    private static final Logger LOG = Logger.getLogger(IncidentResource.class);

    private final HeimdallSettings settings;
    private final MetricsHistory history;
    private final ThreadDumpService threads;
    private final TraceRegistry traces;
    private final EndpointStatsRegistry endpoints;
    private final MethodStatsRegistry methods;
    private final ErrorRegistry errors;
    private final AlertService alerts;
    private final EventLog events;
    private final LogCapture logs;
    private final ConfigResource config;
    private final DiagnosticsService diagnostics;
    private final ObjectMapper objectMapper;
    private final com.fischer.heimdall.jvm.JvmSource source;

    @GET
    @Produces("application/zip")
    public Response bundle() {
        ObjectMapper json = objectMapper.copy().enable(SerializationFeature.INDENT_OUTPUT);
        boolean withLogs = settings.isOn(Feature.LOGS);
        boolean withConfig = settings.isOn(Feature.CONFIG);

        Map<String, Callable<Object>> parts = new LinkedHashMap<>();
        parts.put("summary.json", this::summary);
        parts.put("metrics-3m.json", history::getAll);
        parts.put("metrics-1h.json", history::getPerMinute);
        parts.put("threads.json", threads::dump);
        parts.put("traces.json", traces::getAll);
        parts.put("endpoints.json", endpoints::snapshot);
        parts.put("methods.json", methods::snapshot);
        parts.put("errors.json", errors::list);
        parts.put("alerts.json", () -> Map.of("active", alerts.active(), "history", alerts.history()));
        parts.put("events.json", () -> events.since(0));
        parts.put("vm.json", () -> diagnostics.vmInfo(withConfig));
        if (withLogs) parts.put("logs.json", logs::recent);
        if (withConfig) parts.put("config.json", () -> config.config().getEntity());

        StreamingOutput body = out -> write(out, parts, json);
        String filename = "heimdall-incident-" + ProcessHandle.current().pid() + "-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now()) + ".zip";
        return Response.ok(body)
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .build();
    }

    private static void write(OutputStream out, Map<String, Callable<Object>> parts, ObjectMapper json) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (var part : parts.entrySet()) {
                byte[] content;
                String name = part.getKey();
                try {
                    content = json.writeValueAsBytes(part.getValue().call());
                } catch (Exception e) {
                    LOG.debugv(e, "incident bundle: could not write {0}", name);
                    name = name.replace(".json", ".error.txt");
                    content = ("could not collect: " + e).getBytes(StandardCharsets.UTF_8);
                }
                zip.putNextEntry(new ZipEntry(name));
                zip.write(content);
                zip.closeEntry();
            }
        }
    }

    private Map<String, Object> summary() {
        var config = ConfigProvider.getConfig();
        var runtime = source.runtime();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("createdAt", Instant.now().toString());
        summary.put("application", config.getOptionalValue("quarkus.application.name", String.class).orElse(null));
        summary.put("applicationVersion", config.getOptionalValue("quarkus.application.version", String.class).orElse(null));
        summary.put("heimdallVersion", HeimdallVersion.get());
        summary.put("jvm", source.name());
        summary.put("pid", runtime.getPid());
        summary.put("startedAt", Instant.ofEpochMilli(runtime.getStartTime()).toString());
        summary.put("uptimeMs", runtime.getUptime());
        summary.put("javaVersion", runtime.getSpecVersion() + " (" + runtime.getVmVersion() + ")");
        summary.put("firingAlerts", alerts.active().stream().filter(a -> "firing".equals(a.status())).count());
        summary.put("includesLogs", settings.isOn(Feature.LOGS));
        summary.put("includesConfig", settings.isOn(Feature.CONFIG));
        return summary;
    }
}
