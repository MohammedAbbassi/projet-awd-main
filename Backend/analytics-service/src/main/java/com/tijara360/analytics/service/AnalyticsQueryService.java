package com.tijara360.analytics.service;

import com.tijara360.analytics.dto.DashboardResponse;
import com.tijara360.analytics.dto.SalesPoint;
import com.tijara360.analytics.entity.AnalyticsData;
import com.tijara360.analytics.repository.AnalyticsDataRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.WeekFields;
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
     * Aggregates raw analytics data into {storeId, period, revenue, orders, topProducts}.
     */
    @Transactional(readOnly = true)
    public DashboardResponse buildDashboard(Long storeId, String period) {
        String effectivePeriod = (period == null || period.isBlank()) ? "MONTH" : period.trim().toUpperCase();
        if (!VALID_PERIODS.contains(effectivePeriod)) {
            throw new IllegalArgumentException(
                    "period must be one of " + VALID_PERIODS);
        }
        LocalDateTime from = startOf(effectivePeriod);
        LocalDateTime to = LocalDateTime.now().plusSeconds(1);

        List<AnalyticsData> orderRows = withinStore(
                analyticsDataRepository.findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc(
                        "ORDER_PLACED", from, to), storeId);
        double revenue = orderRows.stream().mapToDouble(AnalyticsData::getValue).sum();
        long orders = orderRows.size();

        // Quantities and revenue of sold product lines, grouped by product name.
        Map<String, Long> quantityByProduct = new LinkedHashMap<>();
        for (AnalyticsData d : withinStore(
                analyticsDataRepository.findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc(
                        "PRODUCT_SOLD", from, to), storeId)) {
            String product = productName(d);
            quantityByProduct.merge(product, d.getValue().longValue(), Long::sum);
        }
        Map<String, Double> revenueByProduct = new HashMap<>();
        for (AnalyticsData d : withinStore(
                analyticsDataRepository.findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc(
                        "PRODUCT_REVENUE", from, to), storeId)) {
            revenueByProduct.merge(productName(d), d.getValue(), Double::sum);
        }

        List<DashboardResponse.TopProduct> topProducts = quantityByProduct.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(5)
                .map(e -> new DashboardResponse.TopProduct(
                        e.getKey(), e.getValue(), revenueByProduct.getOrDefault(e.getKey(), 0.0)))
                .collect(Collectors.toList());

        return new DashboardResponse(storeId, effectivePeriod, revenue, orders, topProducts);
    }

    /**
     * GET /analytics/sales?from={date}&to={date}&groupBy={unit}
     * Returns a continuous time-series list of {period, orders, revenue} points.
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
        String effectiveGroupBy = (groupBy == null || groupBy.isBlank()) ? "DAY" : groupBy.trim().toUpperCase();
        if (!VALID_GROUP_BY.contains(effectiveGroupBy)) {
            throw new IllegalArgumentException("groupBy must be one of " + VALID_GROUP_BY);
        }

        LocalDateTime fromTs = fromDate.atStartOfDay();
        LocalDateTime toTs = toDate.plusDays(1).atStartOfDay().minusNanos(1);

        // Pre-fill every bucket in the range so the series is continuous.
        // Each bucket accumulates {orders, revenue}.
        Map<LocalDate, double[]> buckets = new TreeMap<>();
        for (LocalDate cursor = fromDate; !cursor.isAfter(toDate); cursor = cursor.plusDays(1)) {
            buckets.computeIfAbsent(bucketKey(cursor, effectiveGroupBy), k -> new double[]{0, 0});
        }

        List<AnalyticsData> orders = analyticsDataRepository
                .findByDataTypeAndCollectedAtBetweenOrderByCollectedAtAsc("ORDER_PLACED", fromTs, toTs);
        for (AnalyticsData d : orders) {
            LocalDate key = bucketKey(d.getCollectedAt().toLocalDate(), effectiveGroupBy);
            double[] acc = buckets.computeIfAbsent(key, k -> new double[]{0, 0});
            acc[0] += 1;            // order count
            acc[1] += d.getValue(); // revenue
        }

        List<SalesPoint> result = new ArrayList<>(buckets.size());
        buckets.forEach((bucketStart, acc) -> result.add(new SalesPoint(
                bucketStart, (long) acc[0], acc[1])));
        return result;
    }

    private static LocalDate bucketKey(LocalDate day, String groupBy) {
        return switch (groupBy) {
            case "WEEK" -> day.with(WeekFields.ISO.dayOfWeek(), 1);
            case "MONTH" -> day.withDayOfMonth(1);
            default -> day;
        };
    }

    private static List<AnalyticsData> withinStore(List<AnalyticsData> rows, Long storeId) {
        if (storeId == null) {
            return rows;
        }
        return rows.stream()
                .filter(d -> storeId.equals(d.getStoreId()))
                .collect(Collectors.toList());
    }

    private static String productName(AnalyticsData d) {
        return d.getSourceReference() == null ? "unknown" : d.getSourceReference();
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
