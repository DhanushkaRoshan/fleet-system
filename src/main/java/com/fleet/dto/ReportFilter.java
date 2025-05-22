package com.fleet.dto;

import com.fleet.domain.MaintenanceType;
import java.time.LocalDate;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/** Date range and category filter shared by the report screens and the PDF export. */
@Data
public class ReportFilter {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from = LocalDate.now().withDayOfMonth(1).minusMonths(5);

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to = LocalDate.now();

    private MaintenanceType type;

    /** Guards against a reversed range producing a silently empty report. */
    public void normalise() {
        if (from != null && to != null && from.isAfter(to)) {
            LocalDate swap = from;
            from = to;
            to = swap;
        }
    }

    public String describe() {
        return (from == null ? "the beginning" : from.toString()) + " to " + (to == null ? "today" : to.toString());
    }
}
