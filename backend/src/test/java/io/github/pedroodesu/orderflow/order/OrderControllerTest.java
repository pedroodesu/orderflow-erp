package io.github.pedroodesu.orderflow.order;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Tests the web layer alone, so no database is needed. */
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderRepository repository;

    @MockitoBean
    private OrderService service;

    @Test
    void listsOrders() throws Exception {
        when(repository.findAll()).thenReturn(List.of(new OrderSummary(
                "SO-1001", "Acme Industries", "DRAFT",
                LocalDate.of(2026, 1, 15), new BigDecimal("5000.00"))));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderNumber").value("SO-1001"));
    }

    @Test
    void createsOrder() throws Exception {
        when(service.create(any())).thenReturn("SO-2001");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerCode":"CUST-001","lines":[{"sku":"SKU-100","quantity":1}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value("SO-2001"));
    }

    @Test
    void booksOrder() throws Exception {
        when(service.book("SO-1001")).thenReturn("BOOKED");

        mockMvc.perform(post("/api/orders/SO-1001/book"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"));
    }

    @Test
    void shipsOrder() throws Exception {
        when(service.ship("SO-1001")).thenReturn("SHIPPED");

        mockMvc.perform(post("/api/orders/SO-1001/ship"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPED"));
    }

    @Test
    void invoicesOrder() throws Exception {
        when(service.invoice("SO-1001")).thenReturn("INVOICED");

        mockMvc.perform(post("/api/orders/SO-1001/invoice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVOICED"));
    }

    @Test
    void rejectsOrderWithoutLines() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerCode":"CUST-001","lines":[]}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
