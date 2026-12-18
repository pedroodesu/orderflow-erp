package io.github.pedroodesu.orderflow.order;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints for sales orders. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderRepository repository;
    private final OrderService service;

    public OrderController(OrderRepository repository, OrderService service) {
        this.repository = repository;
        this.service = service;
    }

    @GetMapping
    public List<OrderSummary> list() {
        return repository.findAll();
    }

    @PostMapping("/{orderNumber}/book")
    public Map<String, String> book(@PathVariable String orderNumber) {
        return Map.of("orderNumber", orderNumber, "status", service.book(orderNumber));
    }

    @PostMapping("/{orderNumber}/ship")
    public Map<String, String> ship(@PathVariable String orderNumber) {
        return Map.of("orderNumber", orderNumber, "status", service.ship(orderNumber));
    }

    @PostMapping("/{orderNumber}/invoice")
    public Map<String, String> invoice(@PathVariable String orderNumber) {
        return Map.of("orderNumber", orderNumber, "status", service.invoice(orderNumber));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> create(@Valid @RequestBody NewOrderRequest request) {
        return Map.of("orderNumber", service.create(request));
    }
}
