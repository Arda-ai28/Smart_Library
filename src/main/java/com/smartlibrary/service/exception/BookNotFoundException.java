package com.smartlibrary.service.exception;

/**
 * İstenen ISBN numarasına sahip kitap bulunamadığında fırlatılır.
 */
public class BookNotFoundException extends LibraryException {

    public BookNotFoundException(String isbn) {
        super("Kitap bulunamadı (ISBN: " + isbn + ").");
    }
}
