package com.tijara360.store.controller;
import com.tijara360.store.dto.CategoryRequest;
import com.tijara360.store.entity.*;
import com.tijara360.store.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/stores/{storeId}/categories")
public class CategoryController {
 private final CategoryRepository categories; private final StoreRepository stores;
 public CategoryController(CategoryRepository c,StoreRepository s){categories=c;stores=s;}
 @PostMapping public ResponseEntity<Category> create(@PathVariable Long storeId,@Valid @RequestBody CategoryRequest r){
  Store store=stores.findById(storeId).orElseThrow(()->new com.tijara360.store.service.NotFoundException("Boutique introuvable"));
  Category c=new Category();c.setName(r.name());c.setDescription(r.description());c.setStore(store);
  return ResponseEntity.status(HttpStatus.CREATED).body(categories.save(c));
 }
 @GetMapping public List<Category> list(@PathVariable Long storeId){
  if(!stores.existsById(storeId)) throw new com.tijara360.store.service.NotFoundException("Boutique introuvable");
  return categories.findAll().stream().filter(c->c.getStore().getId().equals(storeId)).toList();
 }
}
