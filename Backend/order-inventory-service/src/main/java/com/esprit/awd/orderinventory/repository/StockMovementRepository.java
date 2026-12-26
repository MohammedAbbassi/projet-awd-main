package com.esprit.awd.orderinventory.repository;

import com.esprit.awd.orderinventory.model.MovementType;
import com.esprit.awd.orderinventory.model.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    Page<StockMovement> findByInventoryProductIdOrderByMovementDateDesc(Long productId, Pageable pageable);

    Page<StockMovement> findByInventoryIdOrderByMovementDateDesc(Long inventoryId, Pageable pageable);

    Page<StockMovement> findAllByOrderByMovementDateDesc(Pageable pageable);

    boolean existsByInventoryIdAndMovementTypeAndReferenceId(Long inventoryId,
                                                             MovementType movementType,
                                                             String referenceId);
}
