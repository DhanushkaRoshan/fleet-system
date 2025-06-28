package com.fleet.service;

import com.fleet.dto.ReportFilter;
import com.fleet.dto.SpendReport;
import com.fleet.repository.MaintenanceRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final int TOP_VEHICLES = 50;

    private final MaintenanceRepository maintenance;

    public ReportService(MaintenanceRepository maintenance) {
        this.maintenance = maintenance;
    }

    public SpendReport spendReport(ReportFilter filter) {
        filter.normalise();
        return new SpendReport(
                filter,
                maintenance.totalSpend(filter.getFrom(), filter.getTo()),
                maintenance.spendByType(filter.getFrom(), filter.getTo()),
                maintenance.spendByVehicle(filter.getFrom(), filter.getTo(),
                        PageRequest.of(0, TOP_VEHICLES)));
    }
}
