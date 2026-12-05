package com.smartlibrary.service.exception;

/**
 * İş kuralı veya doğrulama ihlallerinde fırlatılır.
 */
public class BusinessRuleException extends LibraryException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
