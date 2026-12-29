package com.tijara360.store.service;

import com.tijara360.store.config.RabbitConfig;
import com.tijara360.store.dto.ProductRequest;
import com.tijara360.store.dto.ProductResponse;
import com.tijara360.store.dto.ProductUpdateRequest;
import com.tijara360.store.entity.Product;
import com.tijara360.store.entity.Store;
import com.tijara360.store.event.ProductCreatedEvent;
import com.tijara360.store.repository.CategoryRepository;
import com.tijara360.store.repository.ProductRepository;
import com.tijara360.store.repository.StoreRepository;
import com.tijara360.store.security.StoreSecurityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository products;
    private final StoreRepository stores;
    private final CategoryRepository categories;
    private final RabbitTemplate rabbit;
    private final StoreSecurityService storeSecurity;

    public ProductService(ProductRepository products,
                          StoreRepository stores,
                          CategoryRepository categories,
                          RabbitTemplate rabbit,
                          StoreSecurityService storeSecurity) {
        this.products = products;
        this.stores = stores;
        this.categories = categories;
        this.rabbit = rabbit;
        this.storeSecurity = storeSecurity;
    }

    @Transactional
    public ProductResponse create(Long storeId, ProductRequest req) {
        Store store = stores.findById(storeId)
                .orElseThrow(() -> new NotFoundException("Boutique introuvable: " + storeId));
        storeSecurity.assertOwnerOrAdmin(store);

        Product p = new Product();
        p.setTitle(req.title());
        p.setPrice(req.price());
        p.setDescription(req.description());
        p.setImageUrl(req.imageUrl());
        p.setStore(store);
        if (req.categoryId() != null) {
            p.setCategory(categories.findByIdAndStoreId(req.categoryId(), storeId)
                    .orElseThrow(() -> new NotFoundException("Catégorie introuvable dans cette boutique")));
        }

        Product saved = products.save(p);
        publishProductCreated(saved, storeId);
        return ProductResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        Product p = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Produit introuvable: " + id));
        return ProductResponse.from(p);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> list(Long storeId, Long categoryId, int page, int size) {
        if (!stores.existsById(storeId)) {
            throw new NotFoundException("Boutique introuvable: " + storeId);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<Product> result = categoryId == null
                ? products.findByStoreId(storeId, pageable)
                : products.findByStoreIdAndCategoryId(storeId, categoryId, pageable);
        return result.map(ProductResponse::from);
    }

    @Transactional
    public ProductResponse update(Long id, ProductUpdateRequest req) {
        Product p = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Produit introuvable: " + id));
        storeSecurity.assertOwnerOrAdmin(p.getStore());

        p.setTitle(req.title());
        p.setPrice(req.price());
        p.setStatus(req.status());
        p.setDescription(req.description());
        p.setImageUrl(req.imageUrl());
        if (req.categoryId() == null) {
            p.setCategory(null);
        } else {
            p.setCategory(categories.findByIdAndStoreId(req.categoryId(), p.getStore().getId())
                    .orElseThrow(() -> new NotFoundException("Catégorie introuvable dans cette boutique")));
        }
        return ProductResponse.from(products.save(p));
    }

    @Transactional
    public void delete(Long id) {
        Product p = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Produit introuvable: " + id));
        storeSecurity.assertOwnerOrAdmin(p.getStore());
        products.delete(p);
    }

    private void publishProductCreated(Product saved, Long storeId) {
        try {
            rabbit.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    RabbitConfig.PRODUCT_CREATED_KEY,
                    ProductCreatedEvent.of(saved.getId(), storeId, saved.getPrice())
            );
            log.info("Événement ProductCreated publié pour productId={} (storeId={})", saved.getId(), storeId);
        } catch (Exception e) {
            log.error("Échec de publication RabbitMQ pour ProductCreated (productId={}, storeId={}): {}",
                    saved.getId(), storeId, e.getMessage(), e);
        }
    }
}
