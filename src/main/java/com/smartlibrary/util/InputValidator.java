package com.smartlibrary.util;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Sistem genelinde kullanıcı girdilerini doğrulamak için yardımcı (static) metotlar içerir.
 */
public final class InputValidator {
    public static final String DEFAULT_EMAIL_DOMAIN = "@klu.edu.tr";

    private static final Pattern ISBN_13_PATTERN = Pattern.compile("^\\d{13}$");
    private static final Pattern EMAIL_LOCAL_PART_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+$");
    private static final Pattern GENERAL_EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private InputValidator() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated.");
    }

    /**
     * Verilen metnin null, boş veya yalnızca boşluk karakterlerinden oluşup oluşmadığını kontrol eder.
     */
    public static boolean isNullOrBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Verilen metnin null olmadığını ve en az bir boşluk dışı karakter içerdiğini doğrular.
     */
    public static boolean isNotBlank(String value) {
        return !isNullOrBlank(value);
    }

    /**
     * Boş olmaması gereken bir alan için doğrulama yapar; boşsa IllegalArgumentException fırlatır.
     */
    public static String requireNotBlank(String value, String fieldName) {
        if (isNullOrBlank(value)) {
            throw new IllegalArgumentException(fieldName + " boş olamaz.");
        }
        return value.trim();
    }

    /**
     * ISBN değerinin tam olarak 13 haneli rakamdan oluşup oluşmadığını doğrular.
     */
    public static boolean isValidIsbn(String isbn) {
        return isNotBlank(isbn) && ISBN_13_PATTERN.matcher(isbn).matches();
    }

    /**
     * E-posta adresinin varsayılan kurumsal uzantıya (@klu.edu.tr) sahip geçerli bir adres olduğunu doğrular.
     */
    public static boolean isValidEmail(String email) {
        return isValidEmail(email, DEFAULT_EMAIL_DOMAIN);
    }

    /**
     * E-posta adresinin belirtilen uzantıya (ör. @klu.edu.tr) sahip geçerli bir adres olduğunu doğrular.
     */
    public static boolean isValidEmail(String email, String allowedDomain) {
        if (isNullOrBlank(email) || isNullOrBlank(allowedDomain)) {
            return false;
        }
        String normalizedDomain = allowedDomain.startsWith("@")
                ? allowedDomain.toLowerCase(Locale.ROOT)
                : "@" + allowedDomain.toLowerCase(Locale.ROOT);

        String trimmedEmail = email.trim();
        String lowerEmail = trimmedEmail.toLowerCase(Locale.ROOT);
        if (!lowerEmail.endsWith(normalizedDomain)) {
            return false;
        }

        String localPart = trimmedEmail.substring(0, trimmedEmail.length() - normalizedDomain.length());
        return !localPart.isEmpty() && EMAIL_LOCAL_PART_PATTERN.matcher(localPart).matches();
    }

    /**
     * Genel e-posta formatının (kullanici@alan.uzanti) geçerliliğini doğrular.
     */
    public static boolean isValidEmailFormat(String email) {
        return isNotBlank(email) && GENERAL_EMAIL_PATTERN.matcher(email.trim()).matches();
    }
}
