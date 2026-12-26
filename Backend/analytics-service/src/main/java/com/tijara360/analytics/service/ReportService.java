package com.tijara360.analytics.service;

import com.tijara360.analytics.dto.KpiResponse;
import com.tijara360.analytics.dto.ReportDetailResponse;
import com.tijara360.analytics.dto.ReportRequest;
import com.tijara360.analytics.entity.AnalyticsReport;
import com.tijara360.analytics.repository.AnalyticsReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Report generation lifecycle: POST /reports persists the request as PROCESSING
 * and delegates the heavy aggregation to an asynchronous worker so the request
 * can return 202 Accepted immediately (SOP-101).
 */
@Service
public class ReportService {

    private final AnalyticsReportRepository reportRepository;
    private final ReportGenerationWorker generationWorker;

    public ReportService(AnalyticsReportRepository reportRepository,
                         ReportGenerationWorker generationWorker) {
        this.reportRepository = reportRepository;
        this.generationWorker = generationWorker;
    }

    /**
     * Persists the report request as PROCESSING and kicks off async generation.
     * Repository.save commits before the worker starts, preventing a race where
     * the async thread cannot find the freshly created report.
     *
     * @return the generated report id
     */
    public long submitReport(ReportRequest request) {
        AnalyticsReport.ReportType type;
        try {
            type = AnalyticsReport.ReportType.valueOf(request.type().trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException(
                    "type must be one of SUMMARY, SALES, KPI, INVENTORY, AUDIENCE");
        }
        AnalyticsReport report = new AnalyticsReport(
                type + " report (" + request.period() + ")",
                type,
                request.period());
        report = reportRepository.save(report);
        long reportId = report.getId();

        generationWorker.generateAsync(reportId);
        return reportId;
    }

    @Transactional(readOnly = true)
    public ReportDetailResponse getReport(long id) {
        AnalyticsReport report = reportRepository.findById(id)
                .orElseThrow(() -> new ReportNotFoundException(id));
        List<KpiResponse> kpis = report.getKpis().stream()
                .map(k -> new KpiResponse(
                        k.getId(),
                        k.getName(),
                        k.getValue(),
                        k.getUnit(),
                        k.getCalculatedAt()))
                .toList();
        return new ReportDetailResponse(
                report.getId(),
                report.getTitle(),
                report.getReportType().name(),
                report.getStatus().name(),
                report.getPeriod(),
                report.getGeneratedAt(),
                report.getExportFormat(),
                kpis);
    }

    public static class ReportNotFoundException extends RuntimeException {
        public ReportNotFoundException(long id) {
            super("Report " + id + " not found");
        }
    }
}
