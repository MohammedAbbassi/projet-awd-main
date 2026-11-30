package com.tijara360.store.repository;
import com.tijara360.store.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProductRepository extends JpaRepository<Product, Long> {
    Page<Product> findByStoreId(Long storeId, Pageable pageable);
    Page<Product> findByStoreIdAndCategoryId(Long storeId, Long categoryId, Pageable pageable);
    boolean existsByCategoryId(Long categoryId);
}
