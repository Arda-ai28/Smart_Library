package com.smartlibrary.service.exception;

/**
 * Kullanıcının azami eşzamanlı ödünç alma limiti dolduğunda fırlatılır.
 */
public class BorrowLimitExceededException extends LibraryException {

    public BorrowLimitExceededException(String message) {
        super(message);
    }
}
