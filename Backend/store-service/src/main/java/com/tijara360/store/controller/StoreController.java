package com.tijara360.store.controller;
import com.tijara360.store.dto.StoreRequest;
import com.tijara360.store.entity.Store;
import com.tijara360.store.repository.StoreRepository;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/stores")
public class StoreController {
 private final StoreRepository repo;
 public StoreController(StoreRepository repo){this.repo=repo;}
 @PostMapping public ResponseEntity<Store> create(@Valid @RequestBody StoreRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(new Store(r.name(),r.description(),r.imageUrl())));
 }
 @GetMapping public List<Store> all(){return repo.findAll();}
 @GetMapping("/{id}") public Store one(@PathVariable Long id){return repo.findById(id).orElseThrow(()->new com.tijara360.store.service.NotFoundException("Boutique introuvable"));}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id){
  if(!repo.existsById(id)) throw new com.tijara360.store.service.NotFoundException("Boutique introuvable");
  repo.deleteById(id); return ResponseEntity.noContent().build();
 }
}
