package com.fischer.heimdall.hibernate;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.LinkedHashMap;
import java.util.Map;

@Path("/heimdall/api/database")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class DatabaseResource {
    private final SessionFactory sessionFactory;

    private final SqlRecorder recorder;

    @GET
    public Response database(@QueryParam("top") @DefaultValue("20") int top) {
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
        return Response.ok(view).build();
    }

    @DELETE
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
