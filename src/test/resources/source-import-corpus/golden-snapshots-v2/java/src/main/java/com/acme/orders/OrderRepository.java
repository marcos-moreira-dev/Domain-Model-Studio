package com.acme.orders;

public interface OrderRepository {
    Order findById(String id);
}
