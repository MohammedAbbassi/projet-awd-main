package com.tijara360.store.repository;
import com.tijara360.store.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByIdAndStoreId(Long id, Long storeId);
    List<Category> findByStoreId(Long storeId);
    boolean existsByStoreIdAndNameIgnoreCase(Long storeId, String name);
}
