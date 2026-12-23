package com.esprit.awd.marketing;

import com.esprit.awd.marketing.entity.PerformanceMetric;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PerformanceMetricTest {

    @Test
    void calculateEngagementHandlesZeroReachAndRoundsHalfUp() {
        PerformanceMetric metric = new PerformanceMetric();
        metric.updateMetric(0, 10, 5, 2);
        assertEquals(0.0, metric.getEngagementRate());

        metric.updateMetric(300, 10, 5, 2); // 17 / 300 * 100 = 5.6666... -> 5.67
        assertEquals(5.67, metric.getEngagementRate());
    }

    @Test
    void updateMetricRejectsNegativeValues() {
        PerformanceMetric metric = new PerformanceMetric();
        assertThrows(IllegalArgumentException.class, () -> metric.updateMetric(-1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> metric.updateMetric(100, -5, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> metric.updateMetric(100, 5, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> metric.updateMetric(100, 5, 1, -2));
    }

    @Test
    void calculateEngagementAvoidsIntegerOverflowOnLargeCounts() {
        PerformanceMetric metric = new PerformanceMetric();
        metric.updateMetric(Integer.MAX_VALUE, Integer.MAX_VALUE, 100, 100);
        assertEquals(100.0, metric.getEngagementRate());
    }
}
