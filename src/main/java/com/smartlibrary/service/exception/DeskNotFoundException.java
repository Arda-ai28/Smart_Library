package com.smartlibrary.service.exception;

/**
 * İstenen çalışma masası bulunamadığında fırlatılır.
 */
public class DeskNotFoundException extends LibraryException {

    public DeskNotFoundException(String deskId) {
        super("Çalışma masası bulunamadı (ID: " + deskId + ").");
    }
}
