package com.tijara360.analytics.repository;

import com.tijara360.analytics.entity.Dashboard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DashboardRepository extends JpaRepository<Dashboard, Long> {
    Optional<Dashboard> findByNameAndStoreId(String name, Long storeId);
    List<Dashboard> findByStoreId(Long storeId);
}
