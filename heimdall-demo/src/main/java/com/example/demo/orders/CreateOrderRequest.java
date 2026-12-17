package com.example.demo.orders;

public record CreateOrderRequest(String customer, double total, String password) {
}
