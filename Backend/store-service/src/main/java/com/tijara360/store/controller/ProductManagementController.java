package com.tijara360.store.controller;
import com.tijara360.store.dto.*;
import com.tijara360.store.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/products")
public class ProductManagementController {
 private final ProductService service;
 public ProductManagementController(ProductService service){this.service=service;}
 @PutMapping("/{id}") public ProductResponse update(@PathVariable Long id,@Valid @RequestBody ProductUpdateRequest req){return service.update(id,req);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id){service.delete(id);return ResponseEntity.noContent().build();}
}
