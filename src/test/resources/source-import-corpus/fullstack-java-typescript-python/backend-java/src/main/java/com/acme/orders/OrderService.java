package com.acme.orders;

@Service
public class OrderService {
    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    public java.util.List<OrderDto> list() {
        return java.util.List.of();
    }
}
