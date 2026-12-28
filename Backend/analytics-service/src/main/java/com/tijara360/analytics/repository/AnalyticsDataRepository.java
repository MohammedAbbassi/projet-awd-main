package com.tijara360.analytics.repository;

import com.tijara360.analytics.entity.AnalyticsData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AnalyticsDataRepository extends JpaRepository<AnalyticsData, Long> {

    List<AnalyticsData> findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc(
            String dataType, LocalDateTime from, LocalDateTime to);

    List<AnalyticsData> findByDataTypeAndStoreIdAndCollectedAtBetween(
            String dataType, Long storeId, LocalDateTime from, LocalDateTime to);

    List<AnalyticsData> findByDataTypeAndCollectedAtAfter(String dataType, LocalDateTime from);

    List<AnalyticsData> findByDataTypeAndStoreIdAndCollectedAtAfter(
            String dataType, Long storeId, LocalDateTime from);

    long countByDataType(String dataType);

    @Query("""
            SELECT d.dataType, COALESCE(SUM(d.value), 0) AS totalValue
            FROM AnalyticsData d
            WHERE d.collectedAt BETWEEN :from AND :to
              AND (:storeId IS NULL OR d.storeId = :storeId)
            GROUP BY d.dataType
            """)
    List<Object[]> aggregateByType(@Param("from") LocalDateTime from,
                                   @Param("to") LocalDateTime to,
                                   @Param("storeId") Long storeId);
}
