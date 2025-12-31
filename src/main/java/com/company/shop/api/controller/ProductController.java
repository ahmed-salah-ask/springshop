package com.company.shop.api.controller;

import com.company.shop.api.dto.common.PageResponse;
import com.company.shop.api.dto.product.CreateProductRequest;
import com.company.shop.api.dto.product.ProductResponse;
import com.company.shop.api.dto.product.UpdateProductRequest;
import com.company.shop.application.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product management endpoints")
public class ProductController {

    private static final Logger logger = LoggerFactory.getLogger(ProductController.class);
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "Get all products", description = "Get paginated list of products with optional filtering")
    public ResponseEntity<PageResponse<ProductResponse>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        
        logger.info("TRANSACTION: GET /api/products - page: {}, size: {}, filters: name={}, category={}, minPrice={}, maxPrice={}", 
                page, size, name, category, minPrice, maxPrice);
        
        try {
            PageResponse<ProductResponse> response = productService.getAll(
                    page, size, sortBy, sortDir, name, category, minPrice, maxPrice);
            logger.info("TRANSACTION: GET /api/products successful - returned {} products", response.getContent().size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: GET /api/products failed - Error: {}", e.getMessage());
            throw e;
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID", description = "Get a single product by its ID")
    public ResponseEntity<ProductResponse> getById(@PathVariable Long id) {
        logger.info("TRANSACTION: GET /api/products/{}", id);
        
        try {
            ProductResponse response = productService.getById(id);
            logger.info("TRANSACTION: GET /api/products/{} successful - product: {}", id, response.getName());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: GET /api/products/{} failed - Error: {}", id, e.getMessage());
            throw e;
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create product", description = "Create a new product (ADMIN only)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request, Authentication authentication) {
        logger.info("TRANSACTION: POST /api/products - Creating product: name={}, price={}, stock={}, category={}", 
                request.getName(), request.getPrice(), request.getStock(), request.getCategory());
        MDC.put("username", authentication != null ? authentication.getName() : "unknown");
        
        try {
            ProductResponse response = productService.create(request);
            logger.info("TRANSACTION: POST /api/products successful - Created product ID: {}, name: {}", 
                    response.getId(), response.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: POST /api/products failed - Error: {}", e.getMessage());
            throw e;
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update product", description = "Update an existing product (ADMIN only)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ProductResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request,
            Authentication authentication) {
        logger.info("TRANSACTION: PUT /api/products/{} - Updating product", id);
        MDC.put("username", authentication != null ? authentication.getName() : "unknown");
        
        try {
            ProductResponse response = productService.update(id, request);
            logger.info("TRANSACTION: PUT /api/products/{} successful - Updated product: {}", id, response.getName());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: PUT /api/products/{} failed - Error: {}", id, e.getMessage());
            throw e;
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete product", description = "Soft delete a product (ADMIN only)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        logger.info("TRANSACTION: DELETE /api/products/{} - Soft deleting product", id);
        MDC.put("username", authentication != null ? authentication.getName() : "unknown");
        
        try {
            productService.delete(id);
            logger.info("TRANSACTION: DELETE /api/products/{} successful - Product soft deleted", id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            logger.error("TRANSACTION: DELETE /api/products/{} failed - Error: {}", id, e.getMessage());
            throw e;
        }
    }
}

