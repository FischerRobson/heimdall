package com.fischer.heimdall.profiling;







import java.util.function.BooleanSupplier;

public final class Poll {
    private Poll() {}

    public static void until(long timeoutMs, BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) throw new AssertionError("condition not met in " + timeoutMs + " ms");
            Thread.sleep(200);
        }
    }
}
