package io.github.pedroodesu.orderflow.invoice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Tests the web layer alone, so no database is needed. */
@WebMvcTest(InvoiceController.class)
@WithMockUser
class InvoiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JdbcClient jdbc;

    @MockitoBean
    private ReceivableService service;

    @Test
    void appliesPayment() throws Exception {
        when(service.applyPayment(any(), any())).thenReturn("PARTIALLY_PAID");

        mockMvc.perform(post("/api/invoices/INV-5001/payments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 2000.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));
    }

    @Test
    void rejectsNegativePayment() throws Exception {
        mockMvc.perform(post("/api/invoices/INV-5001/payments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": -5}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
