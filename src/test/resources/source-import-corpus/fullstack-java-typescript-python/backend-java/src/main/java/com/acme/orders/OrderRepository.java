package com.acme.orders;

@Repository
public interface OrderRepository {
    OrderDto findById(Long id);
}
