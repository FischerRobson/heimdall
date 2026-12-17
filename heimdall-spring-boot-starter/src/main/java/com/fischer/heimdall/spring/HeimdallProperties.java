package com.fischer.heimdall.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** The heimdall.* settings, with the same keys as in Quarkus where they mean the same. */
@ConfigurationProperties(prefix = "heimdall")
public class HeimdallProperties {

    /** Off unless set: Heimdall exposes the JVM's internals, turn it on knowingly. */
    private boolean enabled;
    private final Auth auth = new Auth();
    private final Traces traces = new Traces();
    private final History history = new History();
    private final Monitor monitor = new Monitor();
    private final Tracing tracing = new Tracing();
    private final Scheduler scheduler = new Scheduler();
    private final Threaddump threaddump = new Threaddump();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Auth getAuth() { return auth; }
    public Traces getTraces() { return traces; }
    public History getHistory() { return history; }
    public Monitor getMonitor() { return monitor; }
    public Tracing getTracing() { return tracing; }
    public Scheduler getScheduler() { return scheduler; }
    public Threaddump getThreaddump() { return threaddump; }

    public static class Auth {
        /** Full access (Bearer header, or the session cookie the login sets). */
        private String token;
        /** Read-only access. */
        private String readToken;
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getReadToken() { return readToken; }
        public void setReadToken(String readToken) { this.readToken = readToken; }
    }

    public static class Traces {
        private int limit = 100;
        private DataSize maxSize = DataSize.ofMegabytes(16);
        public int getLimit() { return limit; }
        public void setLimit(int limit) { this.limit = limit; }
        public DataSize getMaxSize() { return maxSize; }
        public void setMaxSize(DataSize maxSize) { this.maxSize = maxSize; }
    }

    public static class History {
        private int limit = 60;
        private int longLimit = 60;
        public int getLimit() { return limit; }
        public void setLimit(int limit) { this.limit = limit; }
        public int getLongLimit() { return longLimit; }
        public void setLongLimit(int longLimit) { this.longLimit = longLimit; }
    }

    public static class Monitor {
        private long slowThreshold = 500;
        private double errorRateThreshold = 5;
        public long getSlowThreshold() { return slowThreshold; }
        public void setSlowThreshold(long slowThreshold) { this.slowThreshold = slowThreshold; }
        public double getErrorRateThreshold() { return errorRateThreshold; }
        public void setErrorRateThreshold(double errorRateThreshold) { this.errorRateThreshold = errorRateThreshold; }
    }

    public static class Tracing {
        /** Paths not traced (globs, e.g. /actuator/**); their endpoint stats are still kept. */
        private List<String> excludePaths = new ArrayList<>();
        /** Packages whose beans get method stats and spans; default: the application's own. */
        private List<String> packages = new ArrayList<>();
        public List<String> getExcludePaths() { return excludePaths; }
        public void setExcludePaths(List<String> excludePaths) { this.excludePaths = excludePaths; }
        public List<String> getPackages() { return packages; }
        public void setPackages(List<String> packages) { this.packages = packages; }
    }

    public static class Scheduler {
        private Duration interval = Duration.ofSeconds(3);
        public Duration getInterval() { return interval; }
        public void setInterval(Duration interval) { this.interval = interval; }
    }

    public static class Threaddump {
        private int maxDepth = 100;
        public int getMaxDepth() { return maxDepth; }
        public void setMaxDepth(int maxDepth) { this.maxDepth = maxDepth; }
    }
}
