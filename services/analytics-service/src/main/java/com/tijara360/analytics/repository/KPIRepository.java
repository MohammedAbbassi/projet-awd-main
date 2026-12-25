package com.tijara360.analytics.repository;

import com.tijara360.analytics.entity.KPI;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KPIRepository extends JpaRepository<KPI, Long> {

    Optional<KPI> findFirstByReportIsNullAndStoreIdAndNameOrderByIdDesc(Long storeId, String name);

    Optional<KPI> findFirstByReportIsNullAndStoreIdIsNullAndNameOrderByIdDesc(String name);

    List<KPI> findByStoreId(Long storeId);

    List<KPI> findByReportId(Long reportId);
}
