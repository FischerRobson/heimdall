package com.fischer.heimdall.hibernate;

import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.hibernate.resource.jdbc.spi.StatementInspector;

/** Sees each SQL statement of the default persistence unit as Hibernate prepares it; never changes it. */
@PersistenceUnitExtension
@ApplicationScoped
public class HeimdallStatementInspector implements StatementInspector {

    @Inject
    SqlRecorder recorder;

    @Override
    public String inspect(String sql) {
        try {
            recorder.statement(sql);
        } catch (RuntimeException ignored) {
            // monitoring must never break a query
        }
        return sql;
    }
}
