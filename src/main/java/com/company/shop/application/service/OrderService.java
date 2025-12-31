package com.company.shop.application.service;

import com.company.shop.api.dto.order.CreateOrderRequest;
import com.company.shop.api.dto.common.PageResponse;
import com.company.shop.api.dto.order.OrderResponse;
import com.company.shop.api.mapper.OrderMapper;
import com.company.shop.domain.discount.DiscountAllocation;
import com.company.shop.domain.discount.DiscountContext;
import com.company.shop.domain.discount.DiscountResolver;
import com.company.shop.domain.discount.DiscountStrategy;
import com.company.shop.domain.exception.InsufficientStockException;
import com.company.shop.domain.exception.NotFoundException;
import com.company.shop.domain.model.Order;
import com.company.shop.domain.model.OrderItem;
import com.company.shop.domain.model.Product;
import com.company.shop.domain.model.User;
import com.company.shop.infrastructure.persistence.OrderRepository;
import com.company.shop.infrastructure.persistence.ProductRepository;
import com.company.shop.infrastructure.persistence.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final DiscountResolver discountResolver;
    private final OrderMapper orderMapper;

    public OrderService(
            OrderRepository orderRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            DiscountResolver discountResolver,
            OrderMapper orderMapper) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.discountResolver = discountResolver;
        this.orderMapper = orderMapper;
    }

    @Transactional
    public PlaceOrderResult placeOrder(Long userId, CreateOrderRequest request) {
        logger.debug("SERVICE: Starting order placement transaction for userId: {}", userId);
        
        // Load user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId));
        
        logger.debug("SERVICE: Loaded user - userId: {}, role: {}", user.getId(), user.getRole());

        // Extract product IDs and quantities
        List<Long> productIds = request.getItems().stream()
                .map(CreateOrderRequest.OrderItemRequest::getProductId)
                .toList();

        // Load products with pessimistic lock to prevent concurrent overselling
        List<Product> products = productRepository.findByIdsWithLock(productIds);

        if (products.size() != productIds.size()) {
            throw new NotFoundException("One or more products not found");
        }

        // Validate stock and build order items
        List<OrderItem> orderItems = new ArrayList<>();
        Map<Long, Integer> requestedQuantities = request.getItems().stream()
                .collect(Collectors.toMap(
                        CreateOrderRequest.OrderItemRequest::getProductId,
                        CreateOrderRequest.OrderItemRequest::getQuantity
                ));

        BigDecimal subtotal = BigDecimal.ZERO;

        for (Product product : products) {
            if (product.isDeleted()) {
                throw new NotFoundException("Product not found: " + product.getId());
            }

            Integer requestedQty = requestedQuantities.get(product.getId());
            if (product.getStock() < requestedQty) {
                throw new InsufficientStockException(
                        String.format("Insufficient stock for product '%s'. Available: %d, Requested: %d",
                                product.getName(), product.getStock(), requestedQty));
            }

            OrderItem item = new OrderItem(product, requestedQty);
            orderItems.add(item);
            subtotal = subtotal.add(item.getSubtotal());

            // Decrement stock
            product.setStock(product.getStock() - requestedQty);
        }

        // Compute discount using Chain of Responsibility
        DiscountContext discountContext = new DiscountContext(user, orderItems, subtotal);
        BigDecimal totalDiscount = discountResolver.computeDiscount(discountContext);
        DiscountStrategy appliedStrategy = discountResolver.resolve(discountContext);
        
        logger.debug("SERVICE: Discount computed - strategy: {}, discount: {}, subtotal: {}", 
                appliedStrategy.getName(), totalDiscount, subtotal);

        // Allocate discount to items
        DiscountAllocation.allocateDiscount(orderItems, totalDiscount);

        BigDecimal total = subtotal.subtract(totalDiscount);

        // Create and persist order
        Order order = new Order(user);
        order.setSubtotal(subtotal);
        order.setTotalDiscount(totalDiscount);
        order.setTotal(total);
        order.setAppliedDiscountStrategy(appliedStrategy.getName());

        for (OrderItem item : orderItems) {
            order.addItem(item);
        }

        // Save products (with updated stock) and order
        productRepository.saveAll(products);
        order = orderRepository.save(order);

        logger.info("SERVICE: Order placement transaction completed - orderId: {}, userId: {}, total: {}, discount: {}", 
                order.getId(), userId, order.getTotal(), order.getTotalDiscount());

        return new PlaceOrderResult(order, appliedStrategy);
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long orderId, Long userId, boolean isAdmin) {
        Order order;
        if (isAdmin) {
            order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        } else {
            order = orderRepository.findByIdAndUserId(orderId, userId)
                    .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        }

        // Reconstruct strategy for response (simplified - in real app, might store strategy details)
        DiscountStrategy strategy = null; // Could be reconstructed from order.getAppliedDiscountStrategy()
        return orderMapper.toResponse(order, strategy);
    }

    @Transactional(readOnly = true)
    public OrderResponse getByIdWithStrategy(Long orderId, Long userId, DiscountStrategy appliedStrategy) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
        return orderMapper.toResponse(order, appliedStrategy);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAll(Long userId, boolean isAdmin, int page, int size, String sortBy, String sortDir) {
        size = Math.min(size, 100);
        size = Math.max(size, 1);
        page = Math.max(page, 0);

        Sort sort = sortDir != null && sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy != null ? sortBy : "id").descending()
                : Sort.by(sortBy != null ? sortBy : "id").ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Order> orderPage;
        if (isAdmin) {
            orderPage = orderRepository.findAllOrders(pageable);
        } else {
            orderPage = orderRepository.findByUserId(userId, pageable);
        }

        return new PageResponse<>(
                orderPage.getContent().stream()
                        .map(order -> orderMapper.toResponse(order, null))
                        .toList(),
                orderPage.getNumber(),
                orderPage.getSize(),
                orderPage.getTotalElements(),
                orderPage.getTotalPages(),
                orderPage.isFirst(),
                orderPage.isLast()
        );
    }
}

