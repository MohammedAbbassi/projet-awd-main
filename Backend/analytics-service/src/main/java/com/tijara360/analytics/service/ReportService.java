package com.tijara360.analytics.service;

import com.tijara360.analytics.dto.KpiResponse;
import com.tijara360.analytics.dto.ReportDetailResponse;
import com.tijara360.analytics.dto.ReportRequest;
import com.tijara360.analytics.dto.ReportUpdateRequest;
import com.tijara360.analytics.entity.AnalyticsReport;
import com.tijara360.analytics.repository.AnalyticsReportRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Report generation lifecycle: POST /reports persists the request as PROCESSING
 * and delegates the heavy aggregation to an asynchronous worker so the request
 * can return 202 Accepted immediately (SOP-101). The remaining CRUD operations
 * (list, update, delete) complete the report resource lifecycle.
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
        AnalyticsReport.ReportType type = parseType(request.type());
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
    public List<ReportDetailResponse> listReports(String status, String type) {
        List<AnalyticsReport> reports;
        if (status != null && !status.isBlank()) {
            reports = reportRepository.findByStatus(parseStatus(status));
        } else {
            reports = reportRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        }
        if (type != null && !type.isBlank()) {
            AnalyticsReport.ReportType wanted = parseType(type);
            reports = reports.stream()
                    .filter(report -> report.getReportType() == wanted)
                    .toList();
        }
        return reports.stream().map(this::toDetail).toList();
    }

    @Transactional(readOnly = true)
    public ReportDetailResponse getReport(long id) {
        return toDetail(requireReport(id));
    }

    @Transactional
    public ReportDetailResponse updateReport(long id, ReportUpdateRequest request) {
        AnalyticsReport report = requireReport(id);
        if (request.title() != null && !request.title().isBlank()) {
            report.setTitle(request.title().trim());
        }
        if (request.type() != null && !request.type().isBlank()) {
            report.setReportType(parseType(request.type()));
        }
        if (request.period() != null && !request.period().isBlank()) {
            report.setPeriod(request.period().trim().toUpperCase());
        }
        if (request.exportFormat() != null && !request.exportFormat().isBlank()) {
            report.setExportFormat(request.exportFormat().trim());
        }
        if (request.status() != null && !request.status().isBlank()) {
            report.setStatus(parseStatus(request.status()));
        }
        return toDetail(reportRepository.save(report));
    }

    @Transactional
    public void deleteReport(long id) {
        reportRepository.delete(requireReport(id));
    }

    private AnalyticsReport requireReport(long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new ReportNotFoundException(id));
    }

    private ReportDetailResponse toDetail(AnalyticsReport report) {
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

    private static AnalyticsReport.ReportType parseType(String raw) {
        try {
            return AnalyticsReport.ReportType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException(
                    "type must be one of SUMMARY, SALES, KPI, INVENTORY, AUDIENCE");
        }
    }

    private static AnalyticsReport.ReportStatus parseStatus(String raw) {
        try {
            return AnalyticsReport.ReportStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException(
                    "status must be one of PROCESSING, COMPLETED, FAILED");
        }
    }

    public static class ReportNotFoundException extends ResourceNotFoundException {
        public ReportNotFoundException(long id) {
            super("Report " + id + " not found");
        }
    }
}
