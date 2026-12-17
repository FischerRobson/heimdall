package com.example.it;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class StockService {
    public int stock(long id) {
        return (int) (id % 7);
    }
}
