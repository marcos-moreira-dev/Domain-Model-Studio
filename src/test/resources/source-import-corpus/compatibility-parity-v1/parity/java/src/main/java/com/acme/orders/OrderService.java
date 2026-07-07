package com.acme.orders;
public class OrderService { private final OrderRepository repository; public OrderService(OrderRepository repository){ this.repository=repository; } public void save(Order order){ repository.save(order); } }
