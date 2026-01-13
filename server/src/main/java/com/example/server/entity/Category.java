package com.example.server.entity;

import com.example.server.entity.enums.CategoryType;
import jakarta.persistence.*;

@Entity
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false, unique=true, length=80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=10)
    private CategoryType type;

    public Category() { }

    public Category(String name, CategoryType type) {
        this.name = name;
        this.type = type;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public CategoryType getType() { return type; }

    public void setId(Long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setType(CategoryType type) { this.type = type; }
}
