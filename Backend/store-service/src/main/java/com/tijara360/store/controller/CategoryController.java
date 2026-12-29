package com.tijara360.store.controller;

import com.tijara360.store.dto.CategoryRequest;
import com.tijara360.store.entity.Category;
import com.tijara360.store.entity.Store;
import com.tijara360.store.repository.CategoryRepository;
import com.tijara360.store.repository.ProductRepository;
import com.tijara360.store.repository.StoreRepository;
import com.tijara360.store.security.StoreSecurityService;
import com.tijara360.store.service.NotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/stores/{storeId}/categories")
public class CategoryController {

    private final CategoryRepository categories;
    private final StoreRepository stores;
    private final ProductRepository products;
    private final StoreSecurityService storeSecurity;

    public CategoryController(CategoryRepository categories,
                              StoreRepository stores,
                              ProductRepository products,
                              StoreSecurityService storeSecurity) {
        this.categories = categories;
        this.stores = stores;
        this.products = products;
        this.storeSecurity = storeSecurity;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Category> create(@PathVariable Long storeId, @Valid @RequestBody CategoryRequest r) {
        Store store = stores.findById(storeId)
                .orElseThrow(() -> new NotFoundException("Boutique introuvable"));
        storeSecurity.assertOwnerOrAdmin(store);
        if (categories.existsByStoreIdAndNameIgnoreCase(storeId, r.name())) {
            throw new IllegalStateException("Une catégorie avec ce nom existe déjà dans cette boutique");
        }
        Category c = new Category();
        c.setName(r.name());
        c.setDescription(r.description());
        c.setStore(store);
        return ResponseEntity.status(HttpStatus.CREATED).body(categories.save(c));
    }

    @GetMapping
    public List<Category> list(@PathVariable Long storeId) {
        if (!stores.existsById(storeId)) {
            throw new NotFoundException("Boutique introuvable");
        }
        return categories.findByStoreId(storeId);
    }

    @PutMapping("/{categoryId}")
    @Transactional
    public Category update(@PathVariable Long storeId,
                           @PathVariable Long categoryId,
                           @Valid @RequestBody CategoryRequest r) {
        Category category = categories.findByIdAndStoreId(categoryId, storeId)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable dans cette boutique"));
        storeSecurity.assertOwnerOrAdmin(category.getStore());
        if (!category.getName().equalsIgnoreCase(r.name())
                && categories.existsByStoreIdAndNameIgnoreCase(storeId, r.name())) {
            throw new IllegalStateException("Une catégorie avec ce nom existe déjà dans cette boutique");
        }
        category.setName(r.name());
        category.setDescription(r.description());
        return categories.save(category);
    }

    @DeleteMapping("/{categoryId}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long storeId, @PathVariable Long categoryId) {
        Category category = categories.findByIdAndStoreId(categoryId, storeId)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable dans cette boutique"));
        storeSecurity.assertOwnerOrAdmin(category.getStore());
        if (products.existsByCategoryId(categoryId)) {
            throw new IllegalStateException("Impossible de supprimer une catégorie encore utilisée par des produits");
        }
        categories.delete(category);
        return ResponseEntity.noContent().build();
    }
}
