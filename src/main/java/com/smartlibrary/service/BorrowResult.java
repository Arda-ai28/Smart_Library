package com.smartlibrary.service;

import java.util.Objects;

/**
 * Kitap ödünç alma isteğinin sonucunu (doğrudan ödünç veya bekleme kuyruğu) taşır.
 */
public final class BorrowResult {

    private final boolean borrowed;
    private final boolean waitlisted;
    private final LoanRecord loanRecord;
    private final int waitlistPosition;
    private final String message;

    private BorrowResult(boolean borrowed, boolean waitlisted, LoanRecord loanRecord,
                         int waitlistPosition, String message) {
        this.borrowed = borrowed;
        this.waitlisted = waitlisted;
        this.loanRecord = loanRecord;
        this.waitlistPosition = waitlistPosition;
        this.message = Objects.requireNonNull(message, "Sonuç mesajı boş olamaz.");
    }

    public static BorrowResult borrowed(LoanRecord loanRecord, String message) {
        Objects.requireNonNull(loanRecord, "Ödünç kaydı boş olamaz.");
        return new BorrowResult(true, false, loanRecord, 0, message);
    }

    public static BorrowResult waitlisted(int waitlistPosition, String message) {
        if (waitlistPosition <= 0) {
            throw new IllegalArgumentException("Bekleme sırası 1 veya daha büyük olmalıdır.");
        }
        return new BorrowResult(false, true, null, waitlistPosition, message);
    }

    public boolean isBorrowed() {
        return borrowed;
    }

    public boolean isWaitlisted() {
        return waitlisted;
    }

    public LoanRecord getLoanRecord() {
        return loanRecord;
    }

    public int getWaitlistPosition() {
        return waitlistPosition;
    }

    public String getMessage() {
        return message;
    }
}
