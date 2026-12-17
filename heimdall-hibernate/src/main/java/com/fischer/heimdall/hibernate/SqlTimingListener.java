package com.fischer.heimdall.hibernate;

import org.hibernate.SessionEventListener;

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
