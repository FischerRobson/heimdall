package com.example.it;

import jakarta.enterprise.context.ApplicationScoped;

/** No @HeimdallMonitor: traced only because heimdall.tracing.include names it. */
@ApplicationScoped
public class PriceHandler {

    public double price(long id) {
        return id * 1.5;
    }
}
