package com.tijara360.store.controller;

import com.tijara360.store.dto.ProductResponse;
import com.tijara360.store.dto.ProductUpdateRequest;
import com.tijara360.store.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/products")
public class ProductManagementController {

    private final ProductService service;

    public ProductManagementController(ProductService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public ProductResponse one(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductUpdateRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
