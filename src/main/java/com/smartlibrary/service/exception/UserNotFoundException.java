package com.smartlibrary.service.exception;

/**
 * İstenen üye kaydı bulunamadığında fırlatılır.
 */
public class UserNotFoundException extends LibraryException {

    public UserNotFoundException(String userId) {
        super("Üye bulunamadı (ID: " + userId + ").");
    }
}
