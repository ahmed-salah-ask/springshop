package com.company.shop.infrastructure.persistence;

import com.company.shop.domain.model.Product;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProductSpecification {
    
    public static Specification<Product> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }
    
    public static Specification<Product> nameContains(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        return (root, query, cb) -> 
            cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }
    
    public static Specification<Product> categoryEquals(String category) {
        if (category == null || category.trim().isEmpty()) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("category"), category);
    }
    
    public static Specification<Product> priceBetween(BigDecimal minPrice, BigDecimal maxPrice) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
    
    public static Specification<Product> buildSpecification(
            String name, String category, BigDecimal minPrice, BigDecimal maxPrice) {
        Specification<Product> spec = notDeleted();
        
        if (name != null && !name.trim().isEmpty()) {
            spec = spec.and(nameContains(name));
        }
        if (category != null && !category.trim().isEmpty()) {
            spec = spec.and(categoryEquals(category));
        }
        if (minPrice != null || maxPrice != null) {
            spec = spec.and(priceBetween(minPrice, maxPrice));
        }
        
        return spec;
    }
}

