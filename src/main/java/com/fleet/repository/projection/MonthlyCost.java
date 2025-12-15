package com.fleet.repository.projection;

import java.math.BigDecimal;

public interface MonthlyCost {
    int getYearValue();

    int getMonthValue();

    BigDecimal getTotal();
}
