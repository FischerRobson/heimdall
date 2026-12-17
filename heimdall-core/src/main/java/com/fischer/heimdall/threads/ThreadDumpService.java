package com.fischer.heimdall.threads;

import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.tracing.HeimdallMonitor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
@HeimdallMonitor
public class ThreadDumpService extends ThreadDumps {

    @Inject
    ThreadDumpHistory history;

    @Inject
    void configure(JvmSource source,
                   @ConfigProperty(name = "heimdall.threaddump.max-depth", defaultValue = "100") int maxStackDepth) {
        this.source = source;
        this.maxStackDepth = maxStackDepth;
    }

    /** Captures a dump and keeps it in the history. */
    public ThreadDump captureAndStore() {
        ThreadDump dump = dump();
        history.add(dump);
        return dump;
    }
}
