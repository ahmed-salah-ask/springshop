package com.company.shop;

import com.company.shop.api.dto.auth.LoginRequest;
import com.company.shop.api.dto.auth.LoginResponse;
import com.company.shop.api.dto.order.CreateOrderRequest;
import com.company.shop.api.dto.order.OrderResponse;
import com.company.shop.api.dto.product.CreateProductRequest;
import com.company.shop.api.dto.product.ProductResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockitoTestExecutionListener;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestExecutionListeners({
    DependencyInjectionTestExecutionListener.class,
    DirtiesContextTestExecutionListener.class
    // Excluding MockitoTestExecutionListener to avoid Mockito initialization issues
})
class ShopApplicationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testFullFlow_Login_CreateProduct_PlaceOrder() throws Exception {
        // 1. Login as admin
        LoginRequest loginRequest = new LoginRequest("admin", "password123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponse loginResponse = objectMapper.readValue(
                loginResult.getResponse().getContentAsString(), LoginResponse.class);
        String token = loginResponse.getToken();
        assertNotNull(token);

        // 2. Create a product as admin
        CreateProductRequest productRequest = new CreateProductRequest();
        productRequest.setName("Test Laptop");
        productRequest.setDescription("Test Description");
        productRequest.setPrice(new BigDecimal("999.99"));
        productRequest.setStock(10);
        productRequest.setCategory("Electronics");

        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(productRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        ProductResponse productResponse = objectMapper.readValue(
                productResult.getResponse().getContentAsString(), ProductResponse.class);
        Long productId = productResponse.getId();
        assertNotNull(productId);

        // 3. Login as premium user
        LoginRequest premiumLoginRequest = new LoginRequest("premium", "password123");
        MvcResult premiumLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(premiumLoginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponse premiumLoginResponse = objectMapper.readValue(
                premiumLoginResult.getResponse().getContentAsString(), LoginResponse.class);
        String premiumToken = premiumLoginResponse.getToken();

        // 4. Place an order as premium user
        CreateOrderRequest orderRequest = new CreateOrderRequest();
        CreateOrderRequest.OrderItemRequest itemRequest = new CreateOrderRequest.OrderItemRequest();
        itemRequest.setProductId(productId);
        itemRequest.setQuantity(1);
        orderRequest.setItems(List.of(itemRequest));

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + premiumToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        OrderResponse orderResponse = objectMapper.readValue(
                orderResult.getResponse().getContentAsString(), OrderResponse.class);
        assertNotNull(orderResponse);
        assertNotNull(orderResponse.getId());
        assertTrue(orderResponse.getTotalDiscount().compareTo(BigDecimal.ZERO) >= 0);
    }
}

