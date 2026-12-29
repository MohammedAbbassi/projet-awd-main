package com.esprit.awd.orderinventory.repository;

import com.esprit.awd.orderinventory.model.Order;
import com.esprit.awd.orderinventory.model.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    @Query("""
            SELECT o FROM Order o
            WHERE (:storeId IS NULL OR o.storeId = :storeId)
              AND (:status IS NULL OR o.status = :status)
              AND (:customerId IS NULL OR o.customerId = :customerId)
            """)
    Page<Order> searchOrders(@Param("storeId") Long storeId,
                             @Param("status") OrderStatus status,
                             @Param("customerId") Long customerId,
                             Pageable pageable);
}
