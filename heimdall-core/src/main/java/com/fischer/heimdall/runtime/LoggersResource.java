package com.fischer.heimdall.runtime;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.logmanager.LogContext;
import org.jboss.logmanager.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

@Path("/heimdall/api/logs")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class LoggersResource {
    static final String ROOT = "ROOT";

    private final LogCapture logCapture;
    private final HeimdallSettings settings;
    private final EventLog events;

    private final Map<String, Optional<String>> originals = new ConcurrentHashMap<>();

    public record LoggerView(String name, String level, String effectiveLevel, boolean changed) {}

    public record LevelRequest(String level) {}

    @GET
    @Path("/recent")
    public Response recent() {
        if (!settings.isOn(Feature.LOGS)) return off(Feature.LOGS);
        return Response.ok(logCapture.recent()).build();
    }

    @GET
    @Path("/loggers")
    public Response loggers() {
        if (!settings.isOn(Feature.LOGS)) return off(Feature.LOGS);
        LogContext context = LogContext.getLogContext();
        List<String> names = Collections.list(context.getLoggerNames());
        List<LoggerView> views = new ArrayList<>();
        views.add(view(ROOT));
        names.stream().filter(n -> !n.isEmpty()).sorted().forEach(n -> views.add(view(n)));
        return Response.ok(Map.of("canChange", settings.isOn(Feature.LOG_LEVELS), "loggers", views)).build();
    }

    @PUT
    @Path("/loggers/{name}")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response setLevel(@PathParam("name") String name, LevelRequest request) {
        if (!settings.isOn(Feature.LOG_LEVELS)) return off(Feature.LOG_LEVELS);
        if (request == null || request.level() == null) {
            return Response.status(400).entity(Map.of("message", "level is required")).build();
        }
        Level level;
        try {
            level = LogContext.getLogContext().getLevelForName(request.level().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return Response.status(400).entity(Map.of("message", "unknown level " + request.level())).build();
        }
        Logger logger = logger(name);
        originals.putIfAbsent(name, Optional.ofNullable(logger.getLevel()).map(Level::getName));
        logger.setLevel(level);
        events.record("log-level", "logger " + name + " set to " + level.getName());
        return Response.ok(view(name)).build();
    }

    @DELETE
    @Path("/loggers/{name}")
    public Response reset(@PathParam("name") String name) {
        if (!settings.isOn(Feature.LOG_LEVELS)) return off(Feature.LOG_LEVELS);
        Optional<String> original = originals.remove(name);
        if (original == null) {
            boolean exists = ROOT.equals(name) || LogContext.getLogContext().getLoggerIfExists(name) != null;
            return exists ? Response.ok(view(name)).build()
                    : Response.status(404).entity(Map.of("message", "no logger " + name)).build();
        }
        Logger logger = logger(name);
        logger.setLevel(original.map(l -> LogContext.getLogContext().getLevelForName(l)).orElse(null));
        events.record("log-level", "logger " + name + " reset to " + original.orElse("inherited"));
        return Response.ok(view(name)).build();
    }

    private LoggerView view(String name) {
        Logger logger = logger(name);
        Level own = logger.getLevel();
        return new LoggerView(name, own == null ? null : own.getName(), effective(logger), originals.containsKey(name));
    }

    private static String effective(Logger logger) {
        for (Logger l = logger; l != null; l = l.getParent()) {
            if (l.getLevel() != null) return l.getLevel().getName();
        }
        return "INFO";
    }

    private static Logger logger(String name) {
        return LogContext.getLogContext().getLogger(ROOT.equals(name) ? "" : name);
    }

    static Response off(Feature feature) {
        return Response.status(403)
                .entity(Map.of("message", "turned off (heimdall.features." + feature.key() + ")"))
                .build();
    }

    @ServerExceptionMapper
    public Response mapIllegalArgument(IllegalArgumentException e) {
        return ExceptionMappers.badRequest(e);
    }

    @ServerExceptionMapper
    public Response mapNotFound(NotFoundException e) {
        return ExceptionMappers.notFound();
    }

    @ServerExceptionMapper
    public Response mapNullPointer(NullPointerException e) {
        return ExceptionMappers.nullPointer(e);
    }

    @ServerExceptionMapper
    public Response mapException(Exception e) {
        return ExceptionMappers.internalError(e);
    }
}
