package com.tijara360.analytics.service;

import com.tijara360.analytics.entity.AnalyticsReport;
import com.tijara360.analytics.repository.AnalyticsReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Isolates failure bookkeeping in its own transaction so a FAILED status is
 * persisted even when report generation aborts.
 */
@Service
public class ReportStatusService {

    private final AnalyticsReportRepository reportRepository;

    public ReportStatusService(AnalyticsReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long reportId) {
        reportRepository.findById(reportId).ifPresent(report -> {
            report.setStatus(AnalyticsReport.ReportStatus.FAILED);
            reportRepository.save(report);
        });
    }
}
