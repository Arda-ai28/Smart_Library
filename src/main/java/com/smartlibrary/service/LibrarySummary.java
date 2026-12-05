package com.smartlibrary.service;

/**
 * Kütüphane ve çalışma salonu anlık durum özeti.
 */
public final class LibrarySummary {

    private final int totalBooks;
    private final int availableBooks;
    private final int totalUsers;
    private final int activeLoanCount;
    private final int overdueLoanCount;
    private final int totalWaitlistEntries;
    private final int totalDesks;
    private final int occupiedDesks;
    private final int activeReservationCount;

    public LibrarySummary(int totalBooks, int availableBooks, int totalUsers,
                          int activeLoanCount, int overdueLoanCount, int totalWaitlistEntries,
                          int totalDesks, int occupiedDesks, int activeReservationCount) {
        this.totalBooks = totalBooks;
        this.availableBooks = availableBooks;
        this.totalUsers = totalUsers;
        this.activeLoanCount = activeLoanCount;
        this.overdueLoanCount = overdueLoanCount;
        this.totalWaitlistEntries = totalWaitlistEntries;
        this.totalDesks = totalDesks;
        this.occupiedDesks = occupiedDesks;
        this.activeReservationCount = activeReservationCount;
    }

    public int getTotalBooks() {
        return totalBooks;
    }

    public int getAvailableBooks() {
        return availableBooks;
    }

    public int getTotalUsers() {
        return totalUsers;
    }

    public int getActiveLoanCount() {
        return activeLoanCount;
    }

    public int getOverdueLoanCount() {
        return overdueLoanCount;
    }

    public int getTotalWaitlistEntries() {
        return totalWaitlistEntries;
    }

    public int getTotalDesks() {
        return totalDesks;
    }

    public int getOccupiedDesks() {
        return occupiedDesks;
    }

    public int getActiveReservationCount() {
        return activeReservationCount;
    }
}
