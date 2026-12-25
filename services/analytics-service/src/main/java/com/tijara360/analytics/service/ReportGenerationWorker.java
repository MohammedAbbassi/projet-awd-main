package com.tijara360.analytics.service;

import com.tijara360.analytics.entity.AnalyticsData;
import com.tijara360.analytics.entity.AnalyticsReport;
import com.tijara360.analytics.entity.KPI;
import com.tijara360.analytics.repository.AnalyticsDataRepository;
import com.tijara360.analytics.repository.AnalyticsReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Asynchronous report aggregation. Runs on Spring's task executor because it
 * is invoked from {@link ReportService} through the Spring proxy.
 */
@Service
public class ReportGenerationWorker {

    private static final Logger log = LoggerFactory.getLogger(ReportGenerationWorker.class);

    private final AnalyticsReportRepository reportRepository;
    private final AnalyticsDataRepository dataRepository;
    private final ProjectMetricsService projectMetricsService;
    private final ReportStatusService statusService;

    public ReportGenerationWorker(AnalyticsReportRepository reportRepository,
                                  AnalyticsDataRepository dataRepository,
                                  ProjectMetricsService projectMetricsService,
                                  ReportStatusService statusService) {
        this.reportRepository = reportRepository;
        this.dataRepository = dataRepository;
        this.projectMetricsService = projectMetricsService;
        this.statusService = statusService;
    }

    @Async
    @Transactional
    public void generateAsync(long reportId) {
        try {
            AnalyticsReport report = reportRepository.findById(reportId).orElse(null);
            if (report == null) {
                return;
            }
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime from = periodStart(report.getPeriod(), now);

            List<AnalyticsData> orders = dataRepository
                    .findByDataTypeAndCollectedAtAfter("ORDER_PLACED", from);
            double revenue = orders.stream().mapToDouble(AnalyticsData::getValue).sum();

            report.addKpi(new KPI("TOTAL_REVENUE", revenue, "TND"));
            report.addKpi(new KPI("TOTAL_ORDERS", (double) orders.size(), "orders"));
            report.addKpi(new KPI("TOTAL_USERS",
                    (double) dataRepository.countByDataType("USER_REGISTERED"), "users"));

            // Synchronous OpenFeign query to startup-service, with a local
            // event-driven fallback if the peer service is unreachable.
            long projects = projectMetricsService.fetchLiveProjectCount()
                    .map(Integer::longValue)
                    .orElseGet(projectMetricsService::localProjectCount);
            report.addKpi(new KPI("TOTAL_PROJECTS", (double) projects, "projects"));

            report.setStatus(AnalyticsReport.ReportStatus.COMPLETED);
            report.setGeneratedAt(now);
            report.setExportFormat("JSON");
            reportRepository.save(report);
            log.info("Report {} generated successfully", reportId);
        } catch (Exception e) {
            log.error("Report {} generation failed", reportId, e);
            statusService.markFailed(reportId);
        }
    }

    private LocalDateTime periodStart(String period, LocalDateTime now) {
        String effective = period == null ? "MONTHLY" : period.toUpperCase();
        LocalDate today = now.toLocalDate();
        return switch (effective) {
            case "DAILY" -> today.atStartOfDay();
            case "WEEKLY" -> today.minusDays(7).atStartOfDay();
            case "QUARTERLY" -> now.minusMonths(3);
            case "YEARLY" -> now.minusYears(1);
            default -> today.withDayOfMonth(1).atStartOfDay(); // MONTHLY
        };
    }
}
