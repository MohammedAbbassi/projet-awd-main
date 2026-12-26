package com.tijara360.analytics.service;

import com.tijara360.analytics.dto.MetricRequest;
import com.tijara360.analytics.dto.MetricResponse;
import com.tijara360.analytics.entity.AnalyticsReport;
import com.tijara360.analytics.entity.KPI;
import com.tijara360.analytics.repository.AnalyticsReportRepository;
import com.tijara360.analytics.repository.KPIRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CRUD operations for KPI metrics (rolling store KPIs and report-scoped KPIs).
 */
@Service
public class MetricService {

    private final KPIRepository kpiRepository;
    private final AnalyticsReportRepository reportRepository;

    public MetricService(KPIRepository kpiRepository,
                         AnalyticsReportRepository reportRepository) {
        this.kpiRepository = kpiRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    public List<MetricResponse> list(Long storeId, Long reportId) {
        List<KPI> metrics;
        if (reportId != null) {
            metrics = kpiRepository.findByReportId(reportId);
        } else if (storeId != null) {
            metrics = kpiRepository.findByStoreId(storeId);
        } else {
            metrics = kpiRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        }
        return metrics.stream().map(MetricService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MetricResponse get(long id) {
        return toResponse(requireMetric(id));
    }

    @Transactional
    public MetricResponse create(MetricRequest request) {
        KPI kpi = new KPI(request.name().trim(), request.value(), request.unit().trim(), request.storeId());
        if (request.reportId() != null) {
            kpi.setReport(requireReport(request.reportId()));
        }
        return toResponse(kpiRepository.save(kpi));
    }

    @Transactional
    public MetricResponse update(long id, MetricRequest request) {
        KPI kpi = requireMetric(id);
        kpi.setName(request.name().trim());
        kpi.setValue(request.value());
        kpi.setUnit(request.unit().trim());
        kpi.setStoreId(request.storeId());
        kpi.setReport(request.reportId() == null ? null : requireReport(request.reportId()));
        return toResponse(kpiRepository.save(kpi));
    }

    @Transactional
    public void delete(long id) {
        kpiRepository.delete(requireMetric(id));
    }

    private KPI requireMetric(long id) {
        return kpiRepository.findById(id)
                .orElseThrow(() -> new MetricNotFoundException(id));
    }

    private AnalyticsReport requireReport(long reportId) {
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new ReportService.ReportNotFoundException(reportId));
    }

    private static MetricResponse toResponse(KPI kpi) {
        return new MetricResponse(
                kpi.getId(),
                kpi.getName(),
                kpi.getValue(),
                kpi.getUnit(),
                kpi.getCalculatedAt(),
                kpi.getStoreId(),
                kpi.getReport() == null ? null : kpi.getReport().getId());
    }

    public static class MetricNotFoundException extends ResourceNotFoundException {
        public MetricNotFoundException(long id) {
            super("Metric " + id + " not found");
        }
    }
}
