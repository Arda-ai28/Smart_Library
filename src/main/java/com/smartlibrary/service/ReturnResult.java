package com.smartlibrary.service;

import java.util.Objects;

/**
 * Kitap iade işleminin sonucunu (gecikme cezası ve bekleme listesinden otomatik atama) taşır.
 */
public final class ReturnResult {

    private final LoanRecord returnedLoan;
    private final long lateDays;
    private final double lateFee;
    private final LoanRecord autoAssignedLoan;
    private final String message;

    public ReturnResult(LoanRecord returnedLoan, long lateDays, double lateFee,
                        LoanRecord autoAssignedLoan, String message) {
        this.returnedLoan = Objects.requireNonNull(returnedLoan, "İade kaydı boş olamaz.");
        this.lateDays = Math.max(0L, lateDays);
        this.lateFee = Math.max(0.0, lateFee);
        this.autoAssignedLoan = autoAssignedLoan;
        this.message = Objects.requireNonNull(message, "Sonuç mesajı boş olamaz.");
    }

    public LoanRecord getReturnedLoan() {
        return returnedLoan;
    }

    public long getLateDays() {
        return lateDays;
    }

    public double getLateFee() {
        return lateFee;
    }

    public LoanRecord getAutoAssignedLoan() {
        return autoAssignedLoan;
    }

    public String getMessage() {
        return message;
    }
}
