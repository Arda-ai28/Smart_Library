package com.smartlibrary.model;

/**
 * Öğrenci kullanıcısını temsil eder. En fazla 3 kitap ödünç alabilir.
 */
public class Student extends User {
    public static final int MAX_BOOK_LIMIT = 3;
    public static final String USER_TYPE = "STUDENT";

    public Student() {
        super();
    }

    public Student(String id, String name, String email) {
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
        return "Student{"
                + "id='" + getId() + '\''
                + ", name='" + getName() + '\''
                + ", email='" + getEmail() + '\''
                + ", maxBookLimit=" + getMaxBookLimit()
                + '}';
    }
}
