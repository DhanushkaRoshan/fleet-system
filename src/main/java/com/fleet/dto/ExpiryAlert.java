package com.fleet.dto;

import java.time.LocalDate;

public record ExpiryAlert(String kind, String subject, String detailUrl, LocalDate dueOn, long daysLeft) {

    public String severity() {
        if (daysLeft < 0) {
            return "overdue";
        }
        return daysLeft <= 14 ? "urgent" : "soon";
    }
}
