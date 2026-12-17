package com.fischer.heimdall.hibernate;

import org.hibernate.SessionEventListener;

/**
 * Times JDBC executions. Hibernate creates one per session from
 * {@code hibernate.session.events.auto} (set by this module's
 * META-INF/microprofile-config.properties), so it reaches the recorder statically.
 */
public class SqlTimingListener implements SessionEventListener {

    @Override
    public void jdbcExecuteStatementStart() {
        SqlRecorder recorder = SqlRecorder.instance();
        if (recorder != null) recorder.executionStarted();
    }

    @Override
    public void jdbcExecuteStatementEnd() {
        SqlRecorder recorder = SqlRecorder.instance();
        if (recorder != null) recorder.executionEnded();
    }

    @Override
    public void jdbcExecuteBatchStart() {
        jdbcExecuteStatementStart();
    }

    @Override
    public void jdbcExecuteBatchEnd() {
        jdbcExecuteStatementEnd();
    }
}
