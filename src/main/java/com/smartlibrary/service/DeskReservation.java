package com.smartlibrary.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Servis katmanında çalışma masası rezervasyonunu ve zaman çakışması kontrolünü temsil eder.
 */
public final class DeskReservation {

    private final String reservationId;
    private final String deskId;
    private final String userId;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private boolean active;

    public DeskReservation(String reservationId, String deskId, String userId,
                           LocalDate date, LocalTime startTime, LocalTime endTime) {
        this.reservationId = Objects.requireNonNull(reservationId, "Rezervasyon ID boş olamaz.");
        this.deskId = Objects.requireNonNull(deskId, "Masa ID boş olamaz.");
        this.userId = Objects.requireNonNull(userId, "Kullanıcı ID boş olamaz.");
        this.date = Objects.requireNonNull(date, "Tarih boş olamaz.");
        this.startTime = Objects.requireNonNull(startTime, "Başlangıç saati boş olamaz.");
        this.endTime = Objects.requireNonNull(endTime, "Bitiş saati boş olamaz.");
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("Başlangıç saati bitiş saatinden önce olmalıdır.");
        }
        this.active = true;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getDeskId() {
        return deskId;
    }

    public String getUserId() {
        return userId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public boolean isActive() {
        return active;
    }

    public void cancel() {
        this.active = false;
    }

    /**
     * Aktif rezervasyonun verilen tarih ve saat aralığıyla çakışıp çakışmadığını döndürür.
     * Bitişik zaman aralıkları (ör. 10:00-12:00 ve 12:00-14:00) çakışma sayılmaz.
     */
    public boolean overlaps(LocalDate otherDate, LocalTime otherStart, LocalTime otherEnd) {
        if (!active || otherDate == null || otherStart == null || otherEnd == null) {
            return false;
        }
        return this.date.equals(otherDate)
                && this.startTime.isBefore(otherEnd)
                && otherStart.isBefore(this.endTime);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DeskReservation that)) {
            return false;
        }
        return Objects.equals(reservationId, that.reservationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reservationId);
    }

    @Override
    public String toString() {
        return "DeskReservation{" +
                "reservationId='" + reservationId + '\'' +
                ", deskId='" + deskId + '\'' +
                ", userId='" + userId + '\'' +
                ", date=" + date +
                ", " + startTime + "-" + endTime +
                ", active=" + active +
                '}';
    }
}
