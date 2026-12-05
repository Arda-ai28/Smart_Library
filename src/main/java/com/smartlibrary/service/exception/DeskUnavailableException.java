package com.smartlibrary.service.exception;

/**
 * Seçilen çalışma masası dolu olduğunda veya saat aralığı çakıştığında fırlatılır.
 */
public class DeskUnavailableException extends LibraryException {

    public DeskUnavailableException(String message) {
        super(message);
    }
}
