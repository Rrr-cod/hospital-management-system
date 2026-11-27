package com.hms.shared.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;

public final class FinancialYearUtil {

    public static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");

    private FinancialYearUtil() {
    }

    /**
     * Returns India Financial Year string (e.g., "2026-27") for the given instant in IST.
     */
    public static String currentFinancialYear(Instant instant) {
        LocalDate istDate = instant.atZone(INDIA_ZONE).toLocalDate();
        int year = istDate.getYear();
        int startYear = istDate.getMonth().getValue() >= Month.APRIL.getValue() ? year : year - 1;
        int endYearShort = (startYear + 1) % 100;
        return String.format("%d-%02d", startYear, endYearShort);
    }
}
