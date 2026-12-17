package com.fischer.heimdall.runtime;

import com.fischer.heimdall.events.EventLog;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.jboss.logmanager.LogContext;
import org.jboss.logmanager.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

@ApplicationScoped
@RequiredArgsConstructor
public class LoggersService {
    static final String ROOT = "ROOT";

    private final EventLog events;

    private final Map<String, Optional<String>> originals = new ConcurrentHashMap<>();

    public List<LoggerView> loggers() {
        List<String> names = Collections.list(LogContext.getLogContext().getLoggerNames());
        List<LoggerView> views = new ArrayList<>();
        views.add(view(ROOT));
        names.stream().filter(n -> !n.isEmpty()).sorted().forEach(n -> views.add(view(n)));
        return views;
    }

    public LoggerView setLevel(String name, String levelName) {
        if (levelName == null) throw new IllegalArgumentException("level is required");
        Level level;
        try {
            level = LogContext.getLogContext().getLevelForName(levelName.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown level " + levelName);
        }
        Logger logger = logger(name);
        originals.putIfAbsent(name, Optional.ofNullable(logger.getLevel()).map(Level::getName));
        logger.setLevel(level);
        events.record("log-level", "logger " + name + " set to " + level.getName());
        return view(name);
    }

    public LoggerView reset(String name) {
        Optional<String> original = originals.remove(name);
        if (original == null) {
            boolean exists = ROOT.equals(name) || LogContext.getLogContext().getLoggerIfExists(name) != null;
            if (!exists) throw new NotFoundException();
            return view(name);
        }
        Logger logger = logger(name);
        logger.setLevel(original.map(l -> LogContext.getLogContext().getLevelForName(l)).orElse(null));
        events.record("log-level", "logger " + name + " reset to " + original.orElse("inherited"));
        return view(name);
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
}
