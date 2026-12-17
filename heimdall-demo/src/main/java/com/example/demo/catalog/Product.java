package com.example.demo.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Product {
    @Id
    public Long id;
    public String name;
    public double price;
    @ManyToOne(fetch = FetchType.LAZY)
    public Category category;
}
