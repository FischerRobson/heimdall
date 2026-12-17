package com.example.it;

import jakarta.enterprise.context.ApplicationScoped;

/** Neither annotated nor included: never a span. */
@ApplicationScoped
public class StockService {

    public int stock(long id) {
        return (int) (id % 7);
    }
}
