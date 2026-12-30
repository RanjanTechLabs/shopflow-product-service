
package com.shopflow.product.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.shopflow.product.dto.ProductRequest;
import com.shopflow.product.dto.ProductResponse;
import com.shopflow.product.kafka.ProductCreatedEvent;
import com.shopflow.product.kafka.ProductEventProducer;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import com.shopflow.product.entity.Product;
import com.shopflow.product.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final ProductEventProducer productEventProducer;

    public ProductService(ProductRepository repository,
                          ProductEventProducer productEventProducer) {
        this.repository = repository;
        this.productEventProducer = productEventProducer;
    }

    public Page<ProductResponse> findAll(Pageable pageable) {

        Page<Product> products = repository.findAll(pageable);

        return products.map(product -> new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getImageUrl()
        ));
    }

    @Cacheable(value = "products", key = "#id")
    public ProductResponse findById(String id) {

        Product product = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getImageUrl()
        );
    }

    @CachePut(value = "products", key = "#result.id")
    public ProductResponse create(ProductRequest request) {

        Product product = new Product();
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setImageUrl(request.getImageUrl());

        Product savedProduct = repository.save(product);

        ProductResponse response = new ProductResponse();
        response.setId(savedProduct.getId());
        response.setName(savedProduct.getName());
        response.setDescription(savedProduct.getDescription());
        response.setPrice(savedProduct.getPrice());
        response.setStock(savedProduct.getStock());
        response.setImageUrl(savedProduct.getImageUrl());

        ProductCreatedEvent event = new ProductCreatedEvent();
        event.setId(savedProduct.getId());
        event.setName(savedProduct.getName());
        event.setPrice(savedProduct.getPrice());
        event.setStock(savedProduct.getStock());

        productEventProducer.publishProductCreated(event);

        return response;
    }

    @CachePut(value = "products", key = "#id")
    public ProductResponse update(String id, ProductRequest request) {

        Product product = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setImageUrl(request.getImageUrl());

        Product updatedProduct = repository.save(product);

        return new ProductResponse(
                updatedProduct.getId(),
                updatedProduct.getName(),
                updatedProduct.getDescription(),
                updatedProduct.getPrice(),
                updatedProduct.getStock(),
                updatedProduct.getImageUrl()
        );
    }

    @CacheEvict(value = "products", key = "#id")
    public void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }
}
