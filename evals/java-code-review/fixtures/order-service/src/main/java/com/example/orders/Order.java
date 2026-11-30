package com.example.orders;

import jakarta.persistence.*;
import lombok.Data;
import java.util.List;

@Data
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue
    private Long id;

    private String customerEmail;

    private double total;

    private String status;

    @OneToMany(mappedBy = "order")
    private List<OrderLine> lines;
}
