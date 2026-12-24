package io.github.pedroodesu.orderflow.order;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints for sales orders. */
@Tag(name = "Orders", description = "Sales orders, from creation to invoice")
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderRepository repository;
    private final OrderService service;

    public OrderController(OrderRepository repository, OrderService service) {
        this.repository = repository;
        this.service = service;
    }

    @Operation(summary = "Lists sales orders with their totals")
    @GetMapping
    public List<OrderSummary> list() {
        return repository.findAll();
    }

    @Operation(summary = "Checks credit and stock, then books the order or puts it on hold")
    @PostMapping("/{orderNumber}/book")
    public Map<String, String> book(@PathVariable String orderNumber) {
        return Map.of("orderNumber", orderNumber, "status", service.book(orderNumber));
    }

    @Operation(summary = "Ships a booked order and updates the stock")
    @PostMapping("/{orderNumber}/ship")
    public Map<String, String> ship(@PathVariable String orderNumber) {
        return Map.of("orderNumber", orderNumber, "status", service.ship(orderNumber));
    }

    @Operation(summary = "Invoices a shipped order and posts the journal entry")
    @PostMapping("/{orderNumber}/invoice")
    public Map<String, String> invoice(@PathVariable String orderNumber) {
        return Map.of("orderNumber", orderNumber, "status", service.invoice(orderNumber));
    }

    @Operation(summary = "Cancels an order that has not shipped and releases its stock")
    @PostMapping("/{orderNumber}/cancel")
    public Map<String, String> cancel(@PathVariable String orderNumber,
                                      @Valid @RequestBody CancelOrderRequest request) {
        return Map.of("orderNumber", orderNumber, "status", service.cancel(orderNumber, request.reason()));
    }

    @Operation(summary = "Creates a sales order in DRAFT status")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> create(@Valid @RequestBody NewOrderRequest request) {
        return Map.of("orderNumber", service.create(request));
    }
}
