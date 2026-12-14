package com.riverwatch.alert;

import com.riverwatch.threshold.Severity;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.util.Locale;

/** FR-025: the plain-language Telegram message. Kept under 4096 characters, the Telegram limit. */
public final class AlertMessageBuilder {
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.ENGLISH).withZone(ZoneId.of("Asia/Manila"));

    private AlertMessageBuilder() {}

    public static String build(Severity severity, String barangay, double forecastMm, BigDecimal thresholdMm,
                               int windowHours, Instant at) {
        String advice = switch (severity) {
            case ADVISORY -> "Stay updated and prepare your go-bag.";
            case WARNING -> "Move valuables to higher places and be ready to leave if told to.";
            case CRITICAL -> "Prepare to evacuate now. Follow instructions from your barangay officials.";
        };
        return "RiverWatch Cebu - " + severity.label().toUpperCase(Locale.ENGLISH) + " alert\n"
                + "Barangay " + barangay + "\n"
                + "Forecast rain: " + trim(forecastMm) + " mm in the next " + windowHours + " hours "
                + "(alert level: " + trim(thresholdMm.doubleValue()) + " mm).\n"
                + advice + "\n"
                + "This is based on rainfall forecast data. It is not a flood prediction.\n"
                + "Issued " + FMT.format(at) + ".";
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
