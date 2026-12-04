package com.hopebridge.shared;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class DateTimeUtil {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private DateTimeUtil() {
    }

    public static String toDatabaseValue(LocalDateTime value) {
        return value == null ? null : DATE_TIME_FORMATTER.format(value);
    }

    public static LocalDateTime dateTimeFromDatabase(String value) {
        return value == null || value.isBlank() ? null : LocalDateTime.parse(value, DATE_TIME_FORMATTER);
    }

    public static String toDatabaseValue(LocalDate value) {
        return value == null ? null : DATE_FORMATTER.format(value);
    }

    public static LocalDate dateFromDatabase(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value, DATE_FORMATTER);
    }
}
