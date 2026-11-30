package com.tijara360.analytics.repository;

import com.tijara360.analytics.domain.Dashboard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DashboardRepository extends JpaRepository<Dashboard, Long> {
    Optional<Dashboard> findByNameAndStoreId(String name, Long storeId);
}
