
package com.shopflow.product.controller;

import java.io.IOException;
import java.util.Map;

import com.shopflow.product.dto.ProductRequest;
import com.shopflow.product.dto.ProductResponse;
import com.shopflow.product.service.ProductImageService;
import com.shopflow.product.service.ProductService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;
    private final ProductImageService imageService;

    @Value("${app.public-base-url:http://localhost:8080}")
    private String publicBaseUrl;

    public ProductController(ProductService service,
                             ProductImageService imageService) {
        this.service = service;
        this.imageService = imageService;
    }

    @GetMapping
    public Page<ProductResponse> findAll(
            @PageableDefault(
                    size = 6,
                    sort = "name",
                    direction = Sort.Direction.ASC
            )
            Pageable pageable) {

        return service.findAll(pageable);
    }

    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable String id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@RequestBody ProductRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ProductResponse update(
            @PathVariable String id,
            @RequestBody ProductRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    // Upload product image
    @PostMapping(
            value = "/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Map<String, String>> uploadImage(
            @RequestParam("file") MultipartFile file) throws IOException {

        String filename = imageService.store(file);

        String imageUrl = publicBaseUrl
                + "/api/products/images/"
                + filename;

        return ResponseEntity.ok(
                Map.of(
                        "filename", filename,
                        "imageUrl", imageUrl
                )
        );
    }

    // Display uploaded product image
    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> getImage(
            @PathVariable String filename) throws IOException {

        Resource image = imageService.load(filename);

        String contentType;

        if (filename.endsWith(".png")) {
            contentType = "image/png";
        } else if (filename.endsWith(".webp")) {
            contentType = "image/webp";
        } else {
            contentType = "image/jpeg";
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
                .contentType(MediaType.parseMediaType(contentType))
                .body(image);
    }
}
