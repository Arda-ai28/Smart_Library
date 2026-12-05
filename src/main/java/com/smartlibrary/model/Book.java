package com.smartlibrary.model;

import java.util.LinkedList;
import java.util.Objects;
import java.util.Queue;

/**
 * Kütüphanedeki bir kitabı ve bekleme listesini temsil eder.
 */
public class Book {
    private String isbn;
    private String title;
    private String author;
    private boolean isAvailable;
    private Queue<User> waitList;

    public Book() {
        this.isAvailable = true;
        this.waitList = new LinkedList<>();
    }

    public Book(String isbn, String title, String author) {
        this(isbn, title, author, true);
    }

    public Book(String isbn, String title, String author, boolean isAvailable) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.isAvailable = isAvailable;
        this.waitList = new LinkedList<>();
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public Queue<User> getWaitList() {
        return waitList;
    }

    public void setWaitList(Queue<User> waitList) {
        this.waitList = (waitList != null) ? new LinkedList<>(waitList) : new LinkedList<>();
    }

    /**
     * Kullanıcıyı bekleme kuyruğuna ekler. Aynı kullanıcı zaten kuyruktaysa tekrar eklemez.
     */
    public boolean addToWaitList(User user) {
        if (user == null || waitList.contains(user)) {
            return false;
        }
        return waitList.offer(user);
    }

    /**
     * Bekleme kuyruğunun başındaki kullanıcıyı çıkarıp döndürür.
     */
    public User pollWaitList() {
        return waitList.poll();
    }

    /**
     * Bekleme kuyruğunun başındaki kullanıcıyı çıkarmadan döndürür.
     */
    public User peekWaitList() {
        return waitList.peek();
    }

    /**
     * Belirtilen kullanıcıyı bekleme kuyruğundan çıkarır.
     */
    public boolean removeFromWaitList(User user) {
        return user != null && waitList.remove(user);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Book other)) {
            return false;
        }
        return Objects.equals(isbn, other.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return "Book{"
                + "isbn='" + isbn + '\''
                + ", title='" + title + '\''
                + ", author='" + author + '\''
                + ", isAvailable=" + isAvailable
                + ", waitListSize=" + waitList.size()
                + '}';
    }
}
