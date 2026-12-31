package com.bookstore.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "gift_points", nullable = false)
    private int giftPoints;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected User() {
    }

    public User(String email, String passwordHash, String fullName, int giftPoints) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.giftPoints = giftPoints;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public int getGiftPoints() { return giftPoints; }
    public void setGiftPoints(int giftPoints) { this.giftPoints = giftPoints; }
    public Instant getCreatedAt() { return createdAt; }
}
