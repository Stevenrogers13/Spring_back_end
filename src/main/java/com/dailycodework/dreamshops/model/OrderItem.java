package com.dailycodework.dreamshops.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int quantity;

    /** Unit price at the time of purchase (a snapshot, not a live reference to the product price). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    /** Product name at the time of purchase. */
    @Column(nullable = false, length = 200)
    private String productName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    public OrderItem(Product product, int quantity, BigDecimal price) {
        this.product = product;
        this.productName = product.getName();
        this.quantity = quantity;
        this.price = price;
    }
}
