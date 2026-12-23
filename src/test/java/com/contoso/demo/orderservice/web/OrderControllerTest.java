package com.contoso.demo.orderservice.web;

import com.contoso.demo.orderservice.model.Order;
import com.contoso.demo.orderservice.model.OrderStatus;
import com.contoso.demo.orderservice.service.OrderService;
import com.contoso.demo.orderservice.service.OrderService.DeleteResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    @Test
    void listReturnsAllOrders() throws Exception {
        when(orderService.findAll()).thenReturn(Arrays.asList(
                new Order("alice", new BigDecimal("120.50")),
                new Order("bob", new BigDecimal("42.99"))
        ));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].customer").value("alice"));
    }

    @Test
    void getByIdReturns404WhenMissing() throws Exception {
        when(orderService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/orders/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void totalForCustomerReturnsValue() throws Exception {
        when(orderService.totalForCustomer("alice")).thenReturn(new BigDecimal("200.50"));

        mockMvc.perform(get("/api/orders/customer/alice/total"))
                .andExpect(status().isOk())
                .andExpect(content().string("200.50"));
    }

    @Test
    void createReturns201() throws Exception {
        when(orderService.create(any(Order.class)))
                .thenReturn(new Order("dave", new BigDecimal("15.00")));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customer\":\"dave\",\"amount\":15.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer").value("dave"));
    }

    @Test
    void createRejectsInvalidPayload() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createRejectsBlankCustomerAndNonPositiveAmount() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customer\":\"   \",\"amount\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatusReturnsUpdatedOrder() throws Exception {
        Order order = new Order("dave", new BigDecimal("15.00"));
        order.setStatus(OrderStatus.PROCESSING);
        when(orderService.updateStatus(4L, OrderStatus.PROCESSING))
                .thenReturn(Optional.of(order));

        mockMvc.perform(patch("/api/orders/4/status")
                        .param("status", "PROCESSING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PROCESSING"));
    }

    @Test
    void updateStatusReturns404WhenOrderIsMissing() throws Exception {
        when(orderService.updateStatus(99L, OrderStatus.COMPLETED))
                .thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/orders/99/status")
                        .param("status", "COMPLETED"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStatusRejectsUnknownStatus() throws Exception {
        mockMvc.perform(patch("/api/orders/1/status")
                        .param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteReturns204WithNoBody() throws Exception {
        when(orderService.delete(4L)).thenReturn(DeleteResult.DELETED);

        mockMvc.perform(delete("/api/orders/4"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void deleteReturns404WhenOrderIsMissing() throws Exception {
        when(orderService.delete(99L)).thenReturn(DeleteResult.NOT_FOUND);

        mockMvc.perform(delete("/api/orders/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(""));
    }

    @Test
    void deleteReturns409WithMessageWhenOrderIsNotPending() throws Exception {
        when(orderService.delete(4L)).thenReturn(DeleteResult.NOT_PENDING);

        mockMvc.perform(delete("/api/orders/4"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"message\":\"Only pending orders can be deleted.\"}", true));
    }

    @Test
    void allowsCrossOriginDeletePreflight() throws Exception {
        mockMvc.perform(options("/api/orders/4")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "DELETE"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("DELETE")));
    }
}
