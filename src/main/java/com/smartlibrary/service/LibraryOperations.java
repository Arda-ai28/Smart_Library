package com.smartlibrary.service;

import com.smartlibrary.model.Book;
import com.smartlibrary.model.User;

import java.util.List;

/**
 * Kitap kayıt, üye kayıt, ödünç alma, iade, arama ve bekleme sırası iş kuralları arayüzü.
 */
public interface LibraryOperations {

    void registerBook(Book book);

    void registerUser(User user);

    BorrowResult borrowBook(String userId, String isbn);

    ReturnResult returnBook(String userId, String isbn);

    List<User> getWaitlist(String isbn);

    boolean leaveWaitlist(String userId, String isbn);

    List<Book> searchBooks(String query);

    List<LoanRecord> getActiveLoansForUser(String userId);

    List<LoanRecord> getAllActiveLoans();

    List<LoanRecord> getOverdueLoans();

    LibrarySummary getSummary();
}
