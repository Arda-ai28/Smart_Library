package com.smartlibrary.service.exception;

/**
 * SmartLibrary iş mantığı katmanındaki tüm alan istisnaları için temel sınıf.
 */
public class LibraryException extends RuntimeException {

    public LibraryException(String message) {
        super(message);
    }

    public LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}
