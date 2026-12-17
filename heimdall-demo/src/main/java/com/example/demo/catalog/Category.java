package com.example.demo.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Category {
    @Id
    public Long id;
    public String name;
}
