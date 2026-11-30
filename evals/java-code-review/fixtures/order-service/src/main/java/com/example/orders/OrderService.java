package com.example.orders;

import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    @Autowired
    private EntityManager em;

    @Autowired
    private OrderRepository repository;

    private Order lastOrder;

    public List<Order> findByStatus(String status) {
        return em.createQuery("select o from Order o where o.status = '" + status + "'", Order.class)
                .getResultList();
    }

    public List<Double> totals() {
        List<Double> result = new ArrayList<>();
        for (Order order : repository.findAll()) {
            double sum = 0;
            for (OrderLine line : order.getLines()) {
                sum += line.getQuantity() * line.getUnitPrice();
            }
            result.add(sum);
        }
        return result;
    }

    public Order place(Order order) {
        lastOrder = order;
        try {
            save(order);
            sendConfirmation(order);
        } catch (Exception e) {
            System.out.println("could not place order");
        }
        return order;
    }

    @Transactional
    private void save(Order order) {
        order.setStatus("PLACED");
        repository.save(order);
        order.getLines().forEach(line -> repository.save(order));
    }

    private void sendConfirmation(Order order) throws Exception {
        if (order.getCustomerEmail() == null) {
            throw new Exception("no email");
        }
    }
}
