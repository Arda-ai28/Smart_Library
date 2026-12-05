package com.smartlibrary.model;

/**
 * Akademisyen kullanıcısını temsil eder. En fazla 5 kitap ödünç alabilir.
 */
public class Academic extends User {
    public static final int MAX_BOOK_LIMIT = 5;
    public static final String USER_TYPE = "ACADEMIC";

    public Academic() {
        super();
    }

    public Academic(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public int getMaxBookLimit() {
        return MAX_BOOK_LIMIT;
    }

    @Override
    public String getUserType() {
        return USER_TYPE;
    }

    @Override
    public String toString() {
        return "Academic{"
                + "id='" + getId() + '\''
                + ", name='" + getName() + '\''
                + ", email='" + getEmail() + '\''
                + ", maxBookLimit=" + getMaxBookLimit()
                + '}';
    }
}
