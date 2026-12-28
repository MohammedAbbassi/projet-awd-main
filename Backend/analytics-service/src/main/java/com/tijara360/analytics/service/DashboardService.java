package com.tijara360.analytics.service;

import com.tijara360.analytics.dto.DashboardEntityResponse;
import com.tijara360.analytics.dto.DashboardRequest;
import com.tijara360.analytics.entity.Dashboard;
import com.tijara360.analytics.repository.DashboardRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CRUD operations for persisted dashboard configurations.
 */
@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;

    public DashboardService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    @Transactional(readOnly = true)
    public List<DashboardEntityResponse> list(Long storeId) {
        List<Dashboard> dashboards = storeId != null
                ? dashboardRepository.findByStoreId(storeId)
                : dashboardRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        return dashboards.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DashboardEntityResponse get(long id) {
        return toResponse(requireDashboard(id));
    }

    @Transactional
    public DashboardEntityResponse create(DashboardRequest request) {
        Dashboard dashboard = new Dashboard(request.name().trim(), request.storeId());
        return toResponse(dashboardRepository.save(dashboard));
    }

    @Transactional
    public DashboardEntityResponse update(long id, DashboardRequest request) {
        Dashboard dashboard = requireDashboard(id);
        dashboard.setName(request.name().trim());
        dashboard.setStoreId(request.storeId());
        return toResponse(dashboardRepository.save(dashboard));
    }

    @Transactional
    public void delete(long id) {
        dashboardRepository.delete(requireDashboard(id));
    }

    private Dashboard requireDashboard(long id) {
        return dashboardRepository.findById(id)
                .orElseThrow(() -> new DashboardNotFoundException(id));
    }

    private DashboardEntityResponse toResponse(Dashboard dashboard) {
        return new DashboardEntityResponse(
                dashboard.getId(),
                dashboard.getName(),
                dashboard.getStoreId(),
                dashboard.getCreatedAt(),
                dashboard.getReports().size());
    }

    public static class DashboardNotFoundException extends ResourceNotFoundException {
        public DashboardNotFoundException(long id) {
            super("Dashboard " + id + " not found");
        }
    }
}
