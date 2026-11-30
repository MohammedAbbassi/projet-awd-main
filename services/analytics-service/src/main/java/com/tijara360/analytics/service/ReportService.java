package com.tijara360.analytics.service;

import com.tijara360.analytics.domain.AnalyticsReport;
import com.tijara360.analytics.dto.ReportDetailResponse;
import com.tijara360.analytics.dto.ReportRequest;
import com.tijara360.analytics.repository.AnalyticsReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

/**
 * Report generation lifecycle: 202 Accepted + asynchronous processing,
 * matching the RFC 9110 semantics of POST /reports.
 */
@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final AnalyticsReportRepository reportRepository;

    public ReportService(AnalyticsReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    /**
     * Persists the report request as PROCESSING and kicks off async generation.
     *
     * @return the generated report id
     */
    @Transactional
    public long submitReport(ReportRequest request) {
        AnalyticsReport.ReportType type;
        try {
            type = AnalyticsReport.ReportType.valueOf(request.type().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "type must be one of SUMMARY, SALES, KPI, INVENTORY, AUDIENCE");
        }
        AnalyticsReport report = new AnalyticsReport(
                type + " report (" + request.period() + ")",
                type,
                request.period());
        report = reportRepository.save(report);
        long reportId = report.getId();

        generateAsync(reportId);
        return reportId;
    }

    @Async
    public CompletableFuture<Void> generateAsync(long reportId) {
        try {
            // Simulated heavy aggregation work
            Thread.sleep(500);
            reportRepository.findById(reportId).ifPresent(report -> {
                report.setStatus(AnalyticsReport.ReportStatus.COMPLETED);
                report.setGeneratedAt(LocalDateTime.now());
                report.setExportFormat("JSON");
                reportRepository.save(report);
            });
            log.info("Report {} generated successfully", reportId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            markFailed(reportId);
        } catch (Exception e) {
            log.error("Report {} generation failed", reportId, e);
            markFailed(reportId);
        }
        return CompletableFuture.completedFuture(null);
    }

    private void markFailed(long reportId) {
        reportRepository.findById(reportId).ifPresent(report -> {
            report.setStatus(AnalyticsReport.ReportStatus.FAILED);
            reportRepository.save(report);
        });
    }

    @Transactional(readOnly = true)
    public ReportDetailResponse getReport(long id) {
        AnalyticsReport report = reportRepository.findById(id)
                .orElseThrow(() -> new ReportNotFoundException(id));
        return new ReportDetailResponse(
                report.getId(),
                report.getTitle(),
                report.getType().name(),
                report.getStatus().name(),
                report.getPeriod(),
                report.getGeneratedAt(),
                report.getExportFormat());
    }

    public static class ReportNotFoundException extends RuntimeException {
        public ReportNotFoundException(long id) {
            super("Report " + id + " not found");
        }
    }
}
