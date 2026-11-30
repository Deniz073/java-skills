package com.example.orders;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
public class OrderLine {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne
    private Order order;

    private String sku;

    private int quantity;

    private double unitPrice;
}
