package com.fleet.service;

import com.fleet.domain.Employee;
import com.fleet.domain.RecordStatus;
import com.fleet.domain.ScheduleStatus;
import com.fleet.domain.UserRole;
import com.fleet.domain.Vehicle;
import com.fleet.dto.DashboardView;
import com.fleet.dto.ExpiryAlert;
import com.fleet.repository.EmployeeRepository;
import com.fleet.repository.MaintenanceRepository;
import com.fleet.repository.ScheduleRepository;
import com.fleet.repository.VehicleRepository;
import com.fleet.repository.projection.CostByType;
import com.fleet.repository.projection.MonthlyCost;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Assembles the dashboard in one place so the view template stays free of queries. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int ALERT_HORIZON_DAYS = 60;
    private static final int TREND_MONTHS = 12;
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yy");

    private final VehicleRepository vehicles;
    private final EmployeeRepository employees;
    private final ScheduleRepository schedules;
    private final MaintenanceRepository maintenance;

    public DashboardService(VehicleRepository vehicles,
                            EmployeeRepository employees,
                            ScheduleRepository schedules,
                            MaintenanceRepository maintenance) {
        this.vehicles = vehicles;
        this.employees = employees;
        this.schedules = schedules;
        this.maintenance = maintenance;
    }

    public DashboardView build() {
        LocalDate today = LocalDate.now();
        YearMonth thisMonth = YearMonth.from(today);
        YearMonth lastMonth = thisMonth.minusMonths(1);

        BigDecimal spendThisMonth = maintenance.totalSpend(thisMonth.atDay(1), thisMonth.atEndOfMonth());
        BigDecimal spendLastMonth = maintenance.totalSpend(lastMonth.atDay(1), lastMonth.atEndOfMonth());

        List<ExpiryAlert> alerts = collectAlerts(today);

        return new DashboardView(
                vehicles.countByStatus(RecordStatus.ACTIVE),
                employees.countByStatus(RecordStatus.ACTIVE),
                employees.countByStatusAndRole(RecordStatus.ACTIVE, UserRole.DRIVER),
                schedules.countByStatusAndScheduleStatus(RecordStatus.ACTIVE, ScheduleStatus.IN_PROGRESS),
                vehicles.totalFleetPurchaseValue(),
                spendThisMonth,
                spendLastMonth,
                alerts,
                schedules.findBetween(LocalDateTime.now(), LocalDateTime.now().plusDays(7)),
                trendLabels(thisMonth),
                trendTotals(thisMonth),
                categoryLabels(),
                categoryTotals());
    }

    private List<ExpiryAlert> collectAlerts(LocalDate today) {
        LocalDate cutoff = today.plusDays(ALERT_HORIZON_DAYS);
        List<ExpiryAlert> alerts = new ArrayList<>();

        for (Vehicle v : vehicles.findExpiringBefore(cutoff, PageRequest.of(0, 20))) {
            String url = "/vehicles/" + v.getId();
            if (v.getInsuranceExpiryDate() != null && !v.getInsuranceExpiryDate().isAfter(cutoff)) {
                alerts.add(new ExpiryAlert("Insurance", v.getRegistrationNumber(), url,
                        v.getInsuranceExpiryDate(), ChronoUnit.DAYS.between(today, v.getInsuranceExpiryDate())));
            }
            if (v.getLicenceExpiryDate() != null && !v.getLicenceExpiryDate().isAfter(cutoff)) {
                alerts.add(new ExpiryAlert("Vehicle licence", v.getRegistrationNumber(), url,
                        v.getLicenceExpiryDate(), ChronoUnit.DAYS.between(today, v.getLicenceExpiryDate())));
            }
        }
        for (Employee e : employees.findLicencesExpiringBefore(cutoff, PageRequest.of(0, 20))) {
            alerts.add(new ExpiryAlert("Driving licence", e.getName(), "/employees/" + e.getId() + "/edit",
                    e.getLicenceExpiryDate(), ChronoUnit.DAYS.between(today, e.getLicenceExpiryDate())));
        }
        alerts.sort(java.util.Comparator.comparing(ExpiryAlert::dueOn));
        return alerts.size() > 12 ? alerts.subList(0, 12) : alerts;
    }

    /** Twelve month buckets ending with the current month, zero-filled where there was no spend. */
    private List<String> trendLabels(YearMonth current) {
        List<String> labels = new ArrayList<>(TREND_MONTHS);
        for (int i = TREND_MONTHS - 1; i >= 0; i--) {
            labels.add(current.minusMonths(i).format(MONTH_LABEL));
        }
        return labels;
    }

    private List<BigDecimal> trendTotals(YearMonth current) {
        YearMonth first = current.minusMonths(TREND_MONTHS - 1L);
        Map<YearMonth, BigDecimal> byMonth = new HashMap<>();
        for (MonthlyCost row : maintenance.monthlySpendSince(first.atDay(1))) {
            byMonth.put(YearMonth.of(row.getYearValue(), row.getMonthValue()), row.getTotal());
        }
        List<BigDecimal> totals = new ArrayList<>(TREND_MONTHS);
        for (int i = TREND_MONTHS - 1; i >= 0; i--) {
            totals.add(byMonth.getOrDefault(current.minusMonths(i), BigDecimal.ZERO));
        }
        return totals;
    }

    private List<CostByType> yearToDateByType() {
        LocalDate from = LocalDate.now().minusMonths(TREND_MONTHS);
        return maintenance.spendByType(from, LocalDate.now());
    }

    private List<String> categoryLabels() {
        return yearToDateByType().stream().map(c -> c.getType().getLabel()).toList();
    }

    private List<BigDecimal> categoryTotals() {
        return yearToDateByType().stream().map(CostByType::getTotal).toList();
    }
}
