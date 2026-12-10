package edu.itc.shop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

/** A product in the catalogue. The SKU is unique and must not be blank; prices are in cents. */
@Entity
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(nullable = false)
    private String name;

    private int priceCents;

    private int stock;

    private Instant createdAt;

    protected Product() {
        // for JPA
    }

    public Product(String sku, String name, int priceCents) {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("SKU must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name must not be blank");
        }
        if (priceCents < 0) {
            throw new IllegalArgumentException("Price must not be negative: " + priceCents);
        }
        this.sku = sku;
        this.name = name;
        this.priceCents = priceCents;
    }

    public Product(String sku, String name, int priceCents, int stock) {
        this(sku, name, priceCents);
        if (stock < 0) {
            throw new IllegalArgumentException("Stock must not be negative: " + stock);
        }
        this.stock = stock;
    }

    public Long id() {
        return id;
    }

    public String sku() {
        return sku;
    }

    public String name() {
        return name;
    }

    public int priceCents() {
        return priceCents;
    }

    public int stock() {
        return stock;
    }

    public Instant createdAt() {
        return createdAt;
    }

    /** Records when the product was created; set once by ProductService from its Clock. */
    public void markCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** Sets the new stock level; the caller (ProductService.restock) checks it is not negative. */
    public void changeStock(int newStock) {
        this.stock = newStock;
    }
}
