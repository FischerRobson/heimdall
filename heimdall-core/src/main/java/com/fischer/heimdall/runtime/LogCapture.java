package com.fischer.heimdall.runtime;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.jboss.logmanager.ExtLogRecord;
import org.jboss.logmanager.LogContext;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

/**
 * Keeps the application's latest log records in memory (a handler on the root logger)
 * and pushes new ones to the dashboard in batches, once a second.
 *
 * Records from Heimdall itself and from the WebSocket layer are skipped: pushing a
 * batch must never log something that becomes the next batch. Messages and stack
 * traces are truncated; nothing here waits on a client.
 */
@ApplicationScoped
public class LogCapture {

    static final int CAPACITY = 1000;
    private static final int MAX_MESSAGE = 4000;
    private static final int MAX_STACK = 8000;
    private static final String[] IGNORED = {"com.fischer.heimdall.", "io.quarkus.websockets"};

    @Inject
    HeimdallSettings settings;

    @Inject
    LogBroadcaster broadcaster;

    private final AtomicLong seq = new AtomicLong();
    private final Deque<LogEntry> entries = new ArrayDeque<>();
    private final List<LogEntry> pending = new ArrayList<>();
    private final Handler handler = new CaptureHandler();
    private volatile boolean installed;

    void onStart(@Observes StartupEvent event) {
        if (settings.isOn(Feature.LOGS)) install();
    }

    void onStop(@Observes ShutdownEvent event) {
        uninstall();
    }

    synchronized void install() {
        if (installed) return;
        LogContext.getLogContext().getLogger("").addHandler(handler);
        installed = true;
    }

    synchronized void uninstall() {
        if (!installed) return;
        LogContext.getLogContext().getLogger("").removeHandler(handler);
        installed = false;
    }

    /** Oldest first. */
    public synchronized List<LogEntry> recent() {
        return new ArrayList<>(entries);
    }

    @Scheduled(every = "1s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void flush() {
        List<LogEntry> batch;
        synchronized (this) {
            if (pending.isEmpty()) return;
            batch = new ArrayList<>(pending);
            pending.clear();
        }
        if (broadcaster != null) broadcaster.broadcast(batch);
    }

    void capture(LogRecord record) {
        String logger = record.getLoggerName() == null ? "" : record.getLoggerName();
        for (String prefix : IGNORED) {
            if (logger.startsWith(prefix)) return;
        }
        LogEntry entry = new LogEntry(
                seq.incrementAndGet(),
                record.getMillis(),
                record.getLevel() == null ? "INFO" : record.getLevel().getName(),
                logger,
                record instanceof ExtLogRecord ext ? ext.getThreadName() : String.valueOf(record.getLongThreadID()),
                // the same masking as config values and error messages: a password in an
                // exception message or a connection URL must not reach the dashboard
                truncate(mask(message(record)), MAX_MESSAGE),
                record.getThrown() == null ? null : truncate(mask(stackTrace(record.getThrown())), MAX_STACK));
        synchronized (this) {
            if (entries.size() >= CAPACITY) entries.removeFirst();
            entries.addLast(entry);
            if (pending.size() < CAPACITY) pending.add(entry);
        }
    }

    private static final Formatter MESSAGE_FORMAT = new Formatter() {
        @Override
        public String format(LogRecord record) {
            return formatMessage(record);
        }
    };

    private static String message(LogRecord record) {
        if (record instanceof ExtLogRecord ext) return ext.getFormattedMessage();
        return MESSAGE_FORMAT.format(record);
    }

    private static String stackTrace(Throwable t) {
        StringWriter out = new StringWriter();
        t.printStackTrace(new PrintWriter(out));
        return out.toString();
    }

    private static String mask(String value) {
        return value == null ? null : ConfigResource.maskInline(value);
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max) + "... (truncated)";
    }

    private final class CaptureHandler extends Handler {
        @Override
        public void publish(LogRecord record) {
            try {
                capture(record);
            } catch (RuntimeException ignored) {
                // a log handler must never throw into the application's logging call
            }
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    }
}
