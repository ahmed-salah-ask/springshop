package com.company.shop.application.service;

import com.company.shop.api.dto.product.CreateProductRequest;
import com.company.shop.api.dto.product.ProductResponse;
import com.company.shop.api.dto.product.UpdateProductRequest;
import com.company.shop.api.dto.common.PageResponse;
import com.company.shop.api.mapper.ProductMapper;
import com.company.shop.domain.exception.NotFoundException;
import com.company.shop.domain.model.Product;
import com.company.shop.infrastructure.persistence.ProductRepository;
import com.company.shop.infrastructure.persistence.ProductSpecification;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
public class ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public ProductService(ProductRepository productRepository, ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
    }

    @Cacheable(value = "products", key = "#id")
    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        Product product = productRepository.findByIdAndNotDeleted(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        return productMapper.toResponse(product);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getAll(
            int page, int size, String sortBy, String sortDir,
            String name, String category, BigDecimal minPrice, BigDecimal maxPrice) {

        // Validate and limit page size
        size = Math.min(size, 100);
        size = Math.max(size, 1);
        page = Math.max(page, 0);

        Sort sort = sortDir != null && sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy != null ? sortBy : "id").descending()
                : Sort.by(sortBy != null ? sortBy : "id").ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<Product> spec = ProductSpecification.buildSpecification(name, category, minPrice, maxPrice);
        Page<Product> productPage = productRepository.findAll(spec, pageable);

        return new PageResponse<>(
                productPage.getContent().stream()
                        .map(productMapper::toResponse)
                        .toList(),
                productPage.getNumber(),
                productPage.getSize(),
                productPage.getTotalElements(),
                productPage.getTotalPages(),
                productPage.isFirst(),
                productPage.isLast()
        );
    }

    @CacheEvict(value = "products", allEntries = true)
    public ProductResponse create(CreateProductRequest request) {
        logger.debug("SERVICE: Creating product - name: {}, price: {}", request.getName(), request.getPrice());
        Product product = productMapper.toEntity(request);
        product = productRepository.save(product);
        logger.info("SERVICE: Product created - productId: {}, name: {}", product.getId(), product.getName());
        return productMapper.toResponse(product);
    }

    @CacheEvict(value = "products", allEntries = true)
    public ProductResponse update(Long id, UpdateProductRequest request) {
        logger.debug("SERVICE: Updating product - productId: {}", id);
        Product product = productRepository.findByIdAndNotDeleted(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        productMapper.updateEntity(product, request);
        product = productRepository.save(product);
        logger.info("SERVICE: Product updated - productId: {}, name: {}", product.getId(), product.getName());
        return productMapper.toResponse(product);
    }

    @CacheEvict(value = "products", allEntries = true)
    public void delete(Long id) {
        logger.debug("SERVICE: Soft deleting product - productId: {}", id);
        Product product = productRepository.findByIdAndNotDeleted(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
        product.softDelete();
        productRepository.save(product);
        logger.info("SERVICE: Product soft deleted - productId: {}", id);
    }
}

