package com.tijara360.store.controller;

import com.tijara360.store.dto.*;
import com.tijara360.store.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/stores/{storeId}/products")
public class ProductController {
 private final ProductService service;
 public ProductController(ProductService service){this.service=service;}
 @PostMapping
 public ResponseEntity<ProductResponse> create(@PathVariable Long storeId,@Valid @RequestBody ProductRequest req){
  return ResponseEntity.status(HttpStatus.CREATED).body(service.create(storeId,req));
 }
 @GetMapping
 public Page<ProductResponse> list(@PathVariable Long storeId,
   @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="10") int size,
   @RequestParam(required=false) Long category){
  if(page<0 || size<1 || size>100) throw new IllegalArgumentException("page doit être >= 0 et size entre 1 et 100");
  return service.list(storeId,category,page,size);
 }
}
