package com.tijara360.store.controller;

import com.tijara360.store.dto.StoreRequest;
import com.tijara360.store.entity.Store;
import com.tijara360.store.repository.StoreRepository;
import com.tijara360.store.security.StoreSecurityService;
import com.tijara360.store.service.NotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/stores")
public class StoreController {

    private final StoreRepository repo;
    private final StoreSecurityService storeSecurity;

    public StoreController(StoreRepository repo, StoreSecurityService storeSecurity) {
        this.repo = repo;
        this.storeSecurity = storeSecurity;
    }

    @PostMapping
    public ResponseEntity<Store> create(@Valid @RequestBody StoreRequest r) {
        Store store = new Store(r.name(), r.description(), r.imageUrl(), storeSecurity.currentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(store));
    }

    @GetMapping
    public List<Store> all() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public Store one(@PathVariable Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Boutique introuvable"));
    }

    @PutMapping("/{id}")
    public Store update(@PathVariable Long id, @Valid @RequestBody StoreRequest r) {
        Store store = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Boutique introuvable"));
        storeSecurity.assertOwnerOrAdmin(store);
        store.setName(r.name());
        store.setDescription(r.description());
        store.setImageUrl(r.imageUrl());
        return repo.save(store);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Store store = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Boutique introuvable"));
        storeSecurity.assertOwnerOrAdmin(store);
        repo.delete(store);
        return ResponseEntity.noContent().build();
    }
}
