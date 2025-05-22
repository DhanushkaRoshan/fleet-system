package com.fleet.dto;

import java.time.LocalDate;

/** A licence or insurance renewal falling due, shown on the dashboard. */
public record ExpiryAlert(String kind, String subject, String detailUrl, LocalDate dueOn, long daysLeft) {

    public String severity() {
        if (daysLeft < 0) {
            return "overdue";
        }
        return daysLeft <= 14 ? "urgent" : "soon";
    }
}
