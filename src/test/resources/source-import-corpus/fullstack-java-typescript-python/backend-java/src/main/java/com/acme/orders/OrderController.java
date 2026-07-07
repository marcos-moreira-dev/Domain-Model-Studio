package com.acme.orders;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public java.util.List<OrderDto> list() {
        return service.list();
    }
}
