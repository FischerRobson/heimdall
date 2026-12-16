package com.fischer.heimdall.security;

import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Who did what through Heimdall: every action (anything but reading), logins and
 * logouts, and refused attempts. Kept in memory and written to the application log
 * under the {@code heimdall.audit} category, so it outlives a restart wherever the
 * logs go.
 */
@ApplicationScoped
public class AuditLog {

    static final int CAPACITY = 500;
    private static final Logger LOG = Logger.getLogger("heimdall.audit");

    private final Deque<AuditEntry> entries = new ArrayDeque<>();

    public void record(AuditEntry entry) {
        synchronized (this) {
            if (entries.size() >= CAPACITY) entries.removeFirst();
            entries.addLast(entry);
        }
        LOG.infov("{0} {1} by {2} ({3}, {4}) -> {5}", entry.method(), entry.path(), entry.actor(),
                entry.role(), entry.address(), entry.status());
    }

    /** Newest first. */
    public synchronized List<AuditEntry> recent() {
        List<AuditEntry> list = new ArrayList<>(entries);
        Collections.reverse(list);
        return list;
    }
}
