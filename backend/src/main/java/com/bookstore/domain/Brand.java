package com.bookstore.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "brands")
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    protected Brand() {
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
