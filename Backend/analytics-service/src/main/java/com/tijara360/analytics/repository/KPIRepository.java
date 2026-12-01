package com.tijara360.analytics.repository;

import com.tijara360.analytics.domain.KPI;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KPIRepository extends JpaRepository<KPI, Long> {
    Optional<KPI> findByStoreIdAndMetricName(Long storeId, String metricName);
    List<KPI> findByStoreId(Long storeId);
}
