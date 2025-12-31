package com.company.shop.api.controller;

import com.company.shop.api.dto.common.PageResponse;
import com.company.shop.api.dto.order.CreateOrderRequest;
import com.company.shop.api.dto.order.OrderResponse;
import com.company.shop.application.service.OrderService;
import com.company.shop.infrastructure.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Order management endpoints")
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);
    private final OrderService orderService;
    private final JwtUtil jwtUtil;

    public OrderController(OrderService orderService, JwtUtil jwtUtil) {
        this.orderService = orderService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping
    @Operation(summary = "Place order", description = "Create a new order", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody CreateOrderRequest request,
            HttpServletRequest httpRequest) {
        
        String token = extractToken(httpRequest);
        Long userId = jwtUtil.extractUserId(token);
        String username = jwtUtil.extractUsername(token);
        
        MDC.put("userId", String.valueOf(userId));
        MDC.put("username", username);
        
        logger.info("TRANSACTION: POST /api/orders - Placing order for userId: {}, items count: {}", 
                userId, request.getItems().size());
        request.getItems().forEach(item -> 
            logger.debug("TRANSACTION: Order item - productId: {}, quantity: {}", 
                    item.getProductId(), item.getQuantity()));
        
        try {
            var result = orderService.placeOrder(userId, request);
            OrderResponse response = orderService.getByIdWithStrategy(
                    result.getOrder().getId(), userId, result.getAppliedStrategy());
            
            logger.info("TRANSACTION: POST /api/orders successful - Order ID: {}, subtotal: {}, discount: {}, total: {}, strategy: {}", 
                    response.getId(), response.getSubtotal(), response.getTotalDiscount(), 
                    response.getTotal(), result.getAppliedStrategy().getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: POST /api/orders failed - userId: {} - Error: {}", userId, e.getMessage());
            throw e;
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID", description = "Get a single order by its ID (ownership check)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<OrderResponse> getById(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {
        
        String token = extractToken(httpRequest);
        Long userId = jwtUtil.extractUserId(token);
        String role = jwtUtil.extractRole(token);
        boolean isAdmin = "ADMIN".equals(role);
        
        MDC.put("userId", String.valueOf(userId));
        logger.info("TRANSACTION: GET /api/orders/{} - userId: {}, isAdmin: {}", id, userId, isAdmin);
        
        try {
            OrderResponse response = orderService.getById(id, userId, isAdmin);
            logger.info("TRANSACTION: GET /api/orders/{} successful - Order total: {}", id, response.getTotal());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: GET /api/orders/{} failed - Error: {}", id, e.getMessage());
            throw e;
        }
    }

    @GetMapping
    @Operation(summary = "Get all orders", description = "Get paginated list of orders (filtered by ownership)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<PageResponse<OrderResponse>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir,
            HttpServletRequest httpRequest) {
        
        String token = extractToken(httpRequest);
        Long userId = jwtUtil.extractUserId(token);
        String role = jwtUtil.extractRole(token);
        boolean isAdmin = "ADMIN".equals(role);
        
        MDC.put("userId", String.valueOf(userId));
        logger.info("TRANSACTION: GET /api/orders - userId: {}, isAdmin: {}, page: {}, size: {}", 
                userId, isAdmin, page, size);
        
        try {
            PageResponse<OrderResponse> response = orderService.getAll(userId, isAdmin, page, size, sortBy, sortDir);
            logger.info("TRANSACTION: GET /api/orders successful - returned {} orders", response.getContent().size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: GET /api/orders failed - Error: {}", e.getMessage());
            throw e;
        }
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        throw new IllegalStateException("No token found in request");
    }
}

