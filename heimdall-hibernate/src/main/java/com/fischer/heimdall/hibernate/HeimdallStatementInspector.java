package com.fischer.heimdall.hibernate;

import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.hibernate.resource.jdbc.spi.StatementInspector;

@PersistenceUnitExtension
@ApplicationScoped
@RequiredArgsConstructor
public class HeimdallStatementInspector implements StatementInspector {
    private final SqlRecorder recorder;

    @Override
    public String inspect(String sql) {
        try {
            recorder.statement(sql);
        } catch (RuntimeException ignored) {
        }
        return sql;
    }
}
