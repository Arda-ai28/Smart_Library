package com.smartlibrary.service;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Servis katmanında aktif ve tamamlanmış kitap ödünç kayıtlarını temsil eder.
 */
public final class LoanRecord {

    private final String loanId;
    private final String isbn;
    private final String userId;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;

    public LoanRecord(String loanId, String isbn, String userId,
                      LocalDate borrowDate, LocalDate dueDate) {
        this.loanId = Objects.requireNonNull(loanId, "Ödünç ID boş olamaz.");
        this.isbn = Objects.requireNonNull(isbn, "ISBN boş olamaz.");
        this.userId = Objects.requireNonNull(userId, "Kullanıcı ID boş olamaz.");
        this.borrowDate = Objects.requireNonNull(borrowDate, "Ödünç tarihi boş olamaz.");
        this.dueDate = Objects.requireNonNull(dueDate, "Son teslim tarihi boş olamaz.");
        if (dueDate.isBefore(borrowDate)) {
            throw new IllegalArgumentException("Son teslim tarihi ödünç tarihinden önce olamaz.");
        }
    }

    public String getLoanId() {
        return loanId;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getUserId() {
        return userId;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public boolean isActive() {
        return returnDate == null;
    }

    public void markReturned(LocalDate returnDate) {
        Objects.requireNonNull(returnDate, "İade tarihi boş olamaz.");
        if (!isActive()) {
            throw new IllegalStateException("Bu ödünç kaydı zaten iade edilmiş: " + loanId);
        }
        this.returnDate = returnDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LoanRecord that)) {
            return false;
        }
        return Objects.equals(loanId, that.loanId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(loanId);
    }

    @Override
    public String toString() {
        return "LoanRecord{" +
                "loanId='" + loanId + '\'' +
                ", isbn='" + isbn + '\'' +
                ", userId='" + userId + '\'' +
                ", borrowDate=" + borrowDate +
                ", dueDate=" + dueDate +
                ", returnDate=" + returnDate +
                '}';
    }
}
