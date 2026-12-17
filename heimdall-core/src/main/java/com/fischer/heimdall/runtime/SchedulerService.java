package com.fischer.heimdall.runtime;

import com.fischer.heimdall.events.EventLog;
import io.quarkus.scheduler.Scheduler;
import io.quarkus.scheduler.Trigger;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;
import java.util.List;

@ApplicationScoped
@RequiredArgsConstructor
public class SchedulerService {
    private static final String OWN = "com.fischer.heimdall.";

    private final Scheduler scheduler;
    private final EventLog events;

    public boolean isRunning() {
        return scheduler.isRunning();
    }

    public List<SchedulerJob> jobs() {
        return scheduler.getScheduledJobs().stream()
                .filter(t -> !isOwn(t))
                .map(this::toJob)
                .sorted(Comparator.comparing(SchedulerJob::getMethod, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public SchedulerJob pause(String id) {
        return control(id, true);
    }

    public SchedulerJob resume(String id) {
        return control(id, false);
    }

    private SchedulerJob control(String id, boolean pause) {
        Trigger trigger = scheduler.getScheduledJob(id);
        if (trigger == null || isOwn(trigger)) throw new NotFoundException();
        if (pause) scheduler.pause(id);
        else scheduler.resume(id);
        events.record("scheduler", "job " + trigger.getMethodDescription() + (pause ? " paused" : " resumed"));
        return toJob(trigger);
    }

    private SchedulerJob toJob(Trigger t) {
        return new SchedulerJob(t.getId(), t.getMethodDescription(), t.getPreviousFireTime(), t.getNextFireTime(),
                t.isOverdue(), scheduler.isPaused(t.getId()));
    }

    private static boolean isOwn(Trigger trigger) {
        String method = trigger.getMethodDescription();
        return method != null && method.startsWith(OWN);
    }
}
