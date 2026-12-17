package com.fischer.heimdall.hibernate;

import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.hibernate.resource.jdbc.spi.StatementInspector;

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
        }
        return sql;
    }
}
