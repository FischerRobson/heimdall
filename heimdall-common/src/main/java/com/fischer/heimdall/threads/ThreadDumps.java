package com.fischer.heimdall.threads;


import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Thread dumps of a JVM, through its JvmSource. heimdall-core's ThreadDumpService adds the kept history. */
public class ThreadDumps {

    // null: this JVM
    protected com.fischer.heimdall.jvm.JvmSource source;

    protected com.fischer.heimdall.jvm.JvmSource jvm() {
        return source != null ? source : com.fischer.heimdall.jvm.JvmSources.LOCAL;
    }

    // heimdall.threaddump.max-depth
    protected int maxStackDepth = 100;

    public void setMaxStackDepth(int maxStackDepth) {
        this.maxStackDepth = maxStackDepth;
    }

    public ThreadDump dump() {
        ThreadMXBean threadMXBean = jvm().threads();

        ThreadInfo[] threadInfos = threadMXBean.dumpAllThreads(true, true);
        Set<Long> deadlockedIds = findDeadlockedIds(threadMXBean);

        List<ThreadDumpEntry> entries = new ArrayList<>();
        for (ThreadInfo info : threadInfos) {
            if (info == null) continue;
            entries.add(toEntry(info, deadlockedIds));
        }

        return ThreadDump.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(Instant.now())
                .threadCount(entries.size())
                .deadlockedThreadCount(deadlockedIds.size())
                .threads(entries)
                .build();
    }

    private Set<Long> findDeadlockedIds(ThreadMXBean threadMXBean) {
        long[] ids = threadMXBean.findDeadlockedThreads();
        if (ids == null) return Set.of();

        Set<Long> deadlocked = new HashSet<>();
        for (long id : ids) deadlocked.add(id);
        return deadlocked;
    }

    private ThreadDumpEntry toEntry(ThreadInfo info, Set<Long> deadlockedIds) {
        List<String> stackTrace = Arrays.stream(info.getStackTrace())
                .limit(maxStackDepth)
                .map(StackTraceElement::toString)
                .toList();

        return ThreadDumpEntry.builder()
                .id(info.getThreadId())
                .name(info.getThreadName())
                .state(info.getThreadState().name())
                .daemon(info.isDaemon())
                .priority(info.getPriority())
                .lockName(info.getLockName())
                .lockOwnerName(info.getLockOwnerName())
                .lockOwnerId(info.getLockOwnerId())
                .inNative(info.isInNative())
                .suspended(info.isSuspended())
                .deadlocked(deadlockedIds.contains(info.getThreadId()))
                .stackTrace(stackTrace)
                .build();
    }
}
