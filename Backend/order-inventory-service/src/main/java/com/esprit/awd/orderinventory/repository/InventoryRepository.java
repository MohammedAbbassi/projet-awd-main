package com.esprit.awd.orderinventory.repository;

import com.esprit.awd.orderinventory.model.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProductId(Long productId);

    boolean existsByProductId(Long productId);

    Page<Inventory> findByStoreId(Long storeId, Pageable pageable);

    @Query("SELECT i FROM Inventory i WHERE i.quantityAvailable <= i.minimumQuantity AND (:storeId IS NULL OR i.storeId = :storeId)")
    List<Inventory> findLowStockItems(@Param("storeId") Long storeId);
}
