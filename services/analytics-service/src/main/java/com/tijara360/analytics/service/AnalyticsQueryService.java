package com.tijara360.analytics.service;

import com.tijara360.analytics.dto.DashboardResponse;
import com.tijara360.analytics.dto.SalesPoint;
import com.tijara360.analytics.domain.AnalyticsData;
import com.tijara360.analytics.repository.AnalyticsDataRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Read-side of the Analytics bounded context: dashboard KPI aggregation
 * and time-series sales aggregation.
 */
@Service
public class AnalyticsQueryService {

    private static final Set<String> VALID_PERIODS =
            Set.of("TODAY", "WEEK", "MONTH", "QUARTER", "YEAR");
    private static final Set<String> VALID_GROUP_BY =
            Set.of("DAY", "WEEK", "MONTH");

    private final AnalyticsDataRepository analyticsDataRepository;

    public AnalyticsQueryService(AnalyticsDataRepository analyticsDataRepository) {
        this.analyticsDataRepository = analyticsDataRepository;
    }

    /**
     * GET /analytics/dashboard?storeId={id}&period={term}
     * Aggregates raw analytics data into {revenue, orders, topProducts}.
     */
    @Transactional(readOnly = true)
    public DashboardResponse buildDashboard(Long storeId, String period) {
        String effectivePeriod = (period == null || period.isBlank()) ? "MONTH" : period.toUpperCase();
        if (!VALID_PERIODS.contains(effectivePeriod)) {
            throw new IllegalArgumentException(
                    "period must be one of " + VALID_PERIODS);
        }
        LocalDateTime from = startOf(effectivePeriod);
        LocalDateTime to = LocalDateTime.now().plusSeconds(1);

        List<AnalyticsData> rows = analyticsDataRepository
                .findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc("ORDER_PLACED", from, to)
                .stream()
                .filter(d -> storeId == null || storeId.equals(d.getStoreId()))
                .collect(Collectors.toList());

        double revenue = rows.stream().mapToDouble(AnalyticsData::getValue).sum();
        long orders = rows.size();

        // topProducts: PRODUCT_SOLD rows grouped by sourceReference (product name)
        List<AnalyticsData> productRows = analyticsDataRepository
                .findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc("PRODUCT_SOLD", from, to)
                .stream()
                .filter(d -> storeId == null || storeId.equals(d.getStoreId()))
                .collect(Collectors.toList());

        Map<String, long[]> byProduct = new LinkedHashMap<>();
        for (AnalyticsData d : productRows) {
            String product = d.getSourceReference() == null ? "unknown" : d.getSourceReference();
            // value encodes quantity sold; store count in [0], revenue in [1]
            long[] acc = byProduct.computeIfAbsent(product, k -> new long[]{0, 0});
            acc[0] += d.getValue().longValue();
        }
        List<DashboardResponse.TopProduct> topProducts = byProduct.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
                .limit(5)
                .map(e -> new DashboardResponse.TopProduct(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .collect(Collectors.toList());

        return new DashboardResponse(storeId, effectivePeriod, revenue, orders, topProducts);
    }

    /**
     * GET /analytics/sales?from={date}&to={date}&groupBy={unit}
     * Returns a time-series sales aggregation array.
     */
    @Transactional(readOnly = true)
    public List<SalesPoint> salesSeries(String from, String to, String groupBy) {
        LocalDate fromDate;
        LocalDate toDate;
        try {
            fromDate = LocalDate.parse(from);
            toDate = LocalDate.parse(to);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("from and to must be ISO-8601 dates (yyyy-MM-dd)");
        }
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("from date must not be after to date");
        }
        String effectiveGroupBy = (groupBy == null || groupBy.isBlank()) ? "DAY" : groupBy.toUpperCase();
        if (!VALID_GROUP_BY.contains(effectiveGroupBy)) {
            throw new IllegalArgumentException("groupBy must be one of " + VALID_GROUP_BY);
        }

        LocalDateTime fromTs = fromDate.atStartOfDay();
        LocalDateTime toTs = toDate.plusDays(1).atStartOfDay();

        List<AnalyticsData> orders = analyticsDataRepository
                .findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc("ORDER_PLACED", fromTs, toTs);

        // Bucket by day/week/month
        Map<LocalDate, double[]> buckets = new TreeMap<>();
        for (AnalyticsData d : orders) {
            LocalDate day = d.getCollectedAt().toLocalDate();
            LocalDate key = switch (effectiveGroupBy) {
                case "WEEK" -> day.with(java.time.temporal.WeekFields.ISO.dayOfWeek(), 1);
                case "MONTH" -> day.withDayOfMonth(1);
                default -> day;
            };
            double[] acc = buckets.computeIfAbsent(key, k -> new double[]{0, 0});
            acc[0] += 1;          // orders
            acc[1] += d.getValue(); // revenue
        }

        List<SalesPoint> result = new ArrayList<>();
        buckets.forEach((day, acc) -> result.add(new SalesPoint(day, (long) acc[0], acc[1])));
        return result;
    }

    private LocalDateTime startOf(String period) {
        LocalDate today = LocalDate.now();
        return switch (period) {
            case "TODAY" -> today.atStartOfDay();
            case "WEEK" -> today.minusDays(7).atStartOfDay();
            case "QUARTER" -> today.minusMonths(3).atStartOfDay();
            case "YEAR" -> today.minusYears(1).atStartOfDay();
            default -> today.withDayOfMonth(1).atStartOfDay(); // MONTH
        };
    }
}
