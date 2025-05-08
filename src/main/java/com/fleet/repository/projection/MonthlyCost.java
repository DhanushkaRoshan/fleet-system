package com.fleet.repository.projection;

import java.math.BigDecimal;

/** One point on the dashboard's 12-month spend line. */
public interface MonthlyCost {
    int getYearValue();

    int getMonthValue();

    BigDecimal getTotal();
}
