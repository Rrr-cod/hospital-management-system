package com.hms.analytics.service;

import com.hms.shared.context.TenantContext;
import com.hms.shared.util.FinancialYearUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final JdbcTemplate jdbcTemplate;

    public record DailyMetricPoint(String date, BigDecimal revenue, long visits) {}
    public record PaymentModeSlice(String mode, BigDecimal amount) {}

    public record ExecutiveDashboardDto(
            long totalPatients,
            long todaysAppointments,
            long occupiedBeds,
            long totalBeds,
            long pendingLabOrders,
            long lowStockDrugsCount,
            BigDecimal todaysRevenue,
            List<DailyMetricPoint> last7Days,
            List<PaymentModeSlice> paymentModes
    ) {}

    @Transactional(readOnly = true)
    public ExecutiveDashboardDto getExecutiveDashboard() {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        LocalDate todayIst = LocalDate.now(FinancialYearUtil.INDIA_ZONE);

        long totalPatients = queryLong("SELECT COUNT(*) FROM patients WHERE org_id = ? AND deleted_at IS NULL", orgId);
        long todaysAppointments = queryLong(
                "SELECT COUNT(*) FROM appointments WHERE org_id = ? AND branch_id = ? AND appointment_date = ? AND status NOT IN ('CANCELLED','NO_SHOW')",
                orgId, branchId, todayIst);
        long occupiedBeds = queryLong(
                "SELECT COUNT(*) FROM beds WHERE org_id = ? AND branch_id = ? AND status = 'OCCUPIED'", orgId, branchId);
        long totalBeds = queryLong(
                "SELECT COUNT(*) FROM beds WHERE org_id = ? AND branch_id = ?", orgId, branchId);
        long pendingLabOrders = queryLong(
                "SELECT COUNT(*) FROM lab_orders WHERE org_id = ? AND branch_id = ? AND status IN ('ORDERED','SAMPLE_COLLECTED','IN_PROGRESS')",
                orgId, branchId);
        long lowStockDrugs = queryLong("""
                SELECT COUNT(*) FROM drugs d
                WHERE d.org_id = ? AND d.deleted_at IS NULL AND d.is_active = 1
                  AND COALESCE((SELECT SUM(b.qty_available) FROM drug_batches b WHERE b.drug_id = d.id AND b.branch_id = ? AND b.expiry_date > ?), 0) <= d.reorder_level
                """, orgId, branchId, todayIst);

        BigDecimal todaysRevenue = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE org_id = ? AND branch_id = ? AND status = 'CAPTURED' AND DATE(CONVERT_TZ(paid_at, '+00:00', '+05:30')) = ?",
                BigDecimal.class, orgId, branchId, todayIst);

        List<DailyMetricPoint> series = new java.util.ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = todayIst.minusDays(i);
            BigDecimal rev = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE org_id = ? AND branch_id = ? AND status = 'CAPTURED' AND DATE(CONVERT_TZ(paid_at, '+00:00', '+05:30')) = ?",
                    BigDecimal.class, orgId, branchId, d);
            long visits = queryLong(
                    "SELECT COUNT(*) FROM appointments WHERE org_id = ? AND branch_id = ? AND appointment_date = ? AND status NOT IN ('CANCELLED','NO_SHOW')",
                    orgId, branchId, d);
            series.add(new DailyMetricPoint(d.toString(), rev != null ? rev : BigDecimal.ZERO, visits));
        }

        List<PaymentModeSlice> modes = jdbcTemplate.query(
                "SELECT payment_mode, COALESCE(SUM(amount), 0) AS total FROM payments WHERE org_id = ? AND branch_id = ? AND status = 'CAPTURED' GROUP BY payment_mode",
                (rs, rowNum) -> new PaymentModeSlice(rs.getString("payment_mode"), rs.getBigDecimal("total")),
                orgId, branchId);

        return new ExecutiveDashboardDto(
                totalPatients, todaysAppointments, occupiedBeds, totalBeds,
                pendingLabOrders, lowStockDrugs,
                todaysRevenue != null ? todaysRevenue : BigDecimal.ZERO,
                series, modes
        );
    }

    private long queryLong(String sql, Object... args) {
        Long val = jdbcTemplate.queryForObject(sql, Long.class, args);
        return val != null ? val : 0L;
    }
}
