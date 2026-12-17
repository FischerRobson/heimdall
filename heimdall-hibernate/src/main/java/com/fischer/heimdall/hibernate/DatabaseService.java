package com.fischer.heimdall.hibernate;

import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;

import java.util.LinkedHashMap;
import java.util.Map;

@ApplicationScoped
@RequiredArgsConstructor
public class DatabaseService {
    private final SessionFactory sessionFactory;
    private final SqlRecorder recorder;

    public Map<String, Object> snapshot(int top) {
        int limit = Math.max(1, Math.min(top, 100));
        Statistics stats = sessionFactory.getStatistics();
        Map<String, Object> view = new LinkedHashMap<>();
        var rate = recorder.rate();
        view.put("statementsPerSecond", rate.perSecond());
        view.put("statementsLastMinute", rate.calls());
        view.put("timed", recorder.timingSeen());
        view.put("statisticsEnabled", stats.isStatisticsEnabled());
        if (stats.isStatisticsEnabled()) view.put("hibernate", hibernate(stats));
        view.put("slowest", recorder.top("max", limit));
        view.put("mostFrequent", recorder.top("count", limit));
        view.put("mostTime", recorder.top("total", limit));
        return view;
    }

    public void reset() {
        recorder.reset();
        sessionFactory.getStatistics().clear();
    }

    private static Map<String, Object> hibernate(Statistics s) {
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("queries", s.getQueryExecutionCount());
        h.put("slowestQueryMs", s.getQueryExecutionMaxTime());
        h.put("slowestQuery", s.getQueryExecutionMaxTimeQueryString());
        h.put("statementsPrepared", s.getPrepareStatementCount());
        h.put("entitiesLoaded", s.getEntityLoadCount());
        h.put("entitiesFetched", s.getEntityFetchCount());
        h.put("entitiesInserted", s.getEntityInsertCount());
        h.put("entitiesUpdated", s.getEntityUpdateCount());
        h.put("entitiesDeleted", s.getEntityDeleteCount());
        h.put("collectionsLoaded", s.getCollectionLoadCount());
        h.put("collectionsFetched", s.getCollectionFetchCount());
        h.put("secondLevelCacheHits", s.getSecondLevelCacheHitCount());
        h.put("secondLevelCacheMisses", s.getSecondLevelCacheMissCount());
        h.put("secondLevelCachePuts", s.getSecondLevelCachePutCount());
        h.put("queryCacheHits", s.getQueryCacheHitCount());
        h.put("queryCacheMisses", s.getQueryCacheMissCount());
        h.put("transactions", s.getTransactionCount());
        h.put("successfulTransactions", s.getSuccessfulTransactionCount());
        h.put("optimisticFailures", s.getOptimisticFailureCount());
        h.put("sessionsOpened", s.getSessionOpenCount());
        h.put("connectionsObtained", s.getConnectCount());
        h.put("flushes", s.getFlushCount());
        return h;
    }
}
