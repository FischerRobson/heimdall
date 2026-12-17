package com.fischer.heimdall.security;

import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.jbosslog.JBossLog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

@ApplicationScoped
@JBossLog(topic = "heimdall.audit")
public class AuditLog {
    static final int CAPACITY = 500;
    private final Deque<AuditEntry> entries = new ArrayDeque<>();

    public void record(AuditEntry entry) {
        synchronized (this) {
            if (entries.size() >= CAPACITY) entries.removeFirst();
            entries.addLast(entry);
        }
        log.infov("{0} {1} by {2} ({3}, {4}) -> {5}", entry.getMethod(), entry.getPath(), entry.getActor(),
                entry.getRole(), entry.getAddress(), entry.getStatus());
    }

    public synchronized List<AuditEntry> recent() {
        List<AuditEntry> list = new ArrayList<>(entries);
        Collections.reverse(list);
        return list;
    }
}
