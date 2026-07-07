package com.acme.orders;

import java.util.List;

public final class OrderService {
    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    public List<Order> findAll(List<String> ids) {
        return ids.stream().map(repository::findById).toList();
    }
}
