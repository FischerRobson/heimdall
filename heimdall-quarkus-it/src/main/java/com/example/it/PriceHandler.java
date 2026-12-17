package com.example.it;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PriceHandler {
    public double price(long id) {
        return id * 1.5;
    }
}
