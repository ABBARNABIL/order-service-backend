package com.contoso.demo.orderservice.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class OrderApiContractTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void createdAtIsAnIso8601StringWithMillisecondsAndOffset() throws Exception {
        mockMvc.perform(get("/api/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdAt").value(matchesPattern(
                        "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}[+-]\\d{2}:\\d{2}")));
    }

    @Test
    void orderContainsExactlyThePublicFieldsAndNumericAmountKeepsItsScale() throws Exception {
        mockMvc.perform(get("/api/orders/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.*", hasSize(5)))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.customer").isString())
                .andExpect(jsonPath("$.amount").isNumber())
                .andExpect(jsonPath("$.status").isString())
                .andExpect(jsonPath("$.createdAt").isString())
                .andExpect(content().string(matchesPattern("(?s).*\"amount\"\\s*:\\s*120\\.50\\s*[,}].*")));
    }

    @Test
    void customerTotalIsABareDecimalWithTwoPlaces() throws Exception {
        mockMvc.perform(get("/api/orders/customer/alice/total"))
                .andExpect(status().isOk())
                .andExpect(content().string("200.50"));
    }

    @Test
    void invalidOrderReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customer\":\"\",\"amount\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownStatusReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/api/orders/1/status").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingOrderReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listWithTrailingSlashReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/"))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchPreflightAllowsTheFrontendOrigin() throws Exception {
        String origin = "http://localhost:5173";
        mockMvc.perform(options("/api/orders/1/status")
                        .header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, anyOf(is("*"), is(origin))))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("PATCH")));
    }
}
