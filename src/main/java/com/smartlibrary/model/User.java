package com.smartlibrary.model;

import java.util.Objects;

/**
 * Kütüphane sistemindeki tüm kullanıcı tipleri için soyut temel sınıf.
 */
public abstract class User {
    private String id;
    private String name;
    private String email;

    protected User() {
    }

    protected User(String id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    /**
     * Kullanıcının aynı anda ödünç alabileceği maksimum kitap sayısını döndürür.
     */
    public abstract int getMaxBookLimit();

    /**
     * Kalıcılık ve raporlama için kullanıcı tipini döndürür (ör. STUDENT, ACADEMIC).
     */
    public abstract String getUserType();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User other)) {
            return false;
        }
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{"
                + "id='" + id + '\''
                + ", name='" + name + '\''
                + ", email='" + email + '\''
                + ", maxBookLimit=" + getMaxBookLimit()
                + '}';
    }
}
