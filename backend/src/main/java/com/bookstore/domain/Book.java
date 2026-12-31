package com.bookstore.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Column(name = "lead_time_days", nullable = false)
    private int leadTimeDays;

    @Column(name = "cover_color", nullable = false)
    private String coverColor;

    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne(optional = false)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    protected Book() {
    }

    /** Tentative delivery date shown on the product (today + supplier lead time). */
    public LocalDate estimatedDelivery() {
        return LocalDate.now().plusDays(leadTimeDays);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public int getLeadTimeDays() { return leadTimeDays; }
    public String getCoverColor() { return coverColor; }
    public Category getCategory() { return category; }
    public Brand getBrand() { return brand; }
}
