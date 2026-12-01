package com.tijara360.analytics.repository;

import com.tijara360.analytics.domain.AnalyticsReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnalyticsReportRepository extends JpaRepository<AnalyticsReport, Long> {
    List<AnalyticsReport> findByDashboardId(Long dashboardId);
    List<AnalyticsReport> findByStatus(AnalyticsReport.ReportStatus status);
}
