package com.example.orders;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService service;

    @Autowired
    private OrderRepository repository;

    @PostMapping
    public Order create(@RequestBody Order order) {
        return service.place(order);
    }

    @GetMapping
    public List<Order> all() {
        return repository.findAll();
    }

    @GetMapping("/status/{status}")
    public List<Order> byStatus(@PathVariable String status) {
        return service.findByStatus(status);
    }
}
