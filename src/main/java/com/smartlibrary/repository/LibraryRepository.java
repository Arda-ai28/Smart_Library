package com.smartlibrary.repository;

import com.smartlibrary.model.Book;
import com.smartlibrary.model.Desk;
import com.smartlibrary.model.User;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Kitap, kullanıcı ve çalışma masası verilerini bellekte (RAM) HashMap yapılarında tutan depo sınıfı.
 */
public class LibraryRepository {
    private final Map<String, Book> books = new HashMap<>();
    private final Map<String, User> users = new HashMap<>();
    private final Map<String, Desk> desks = new HashMap<>();

    // --- Book Operations ---

    public void addBook(Book book) {
        if (book == null || book.getIsbn() == null || book.getIsbn().isBlank()) {
            throw new IllegalArgumentException("Kitap ve ISBN boş olamaz.");
        }
        books.put(book.getIsbn(), book);
    }

    public Book getBook(String isbn) {
        return books.get(isbn);
    }

    public Optional<Book> findBookByIsbn(String isbn) {
        return Optional.ofNullable(books.get(isbn));
    }

    public Book removeBook(String isbn) {
        return books.remove(isbn);
    }

    public boolean containsBook(String isbn) {
        return books.containsKey(isbn);
    }

    public Collection<Book> getAllBooks() {
        return Collections.unmodifiableCollection(books.values());
    }

    public Map<String, Book> getBooks() {
        return books;
    }

    // --- User Operations ---

    public void addUser(User user) {
        if (user == null || user.getId() == null || user.getId().isBlank()) {
            throw new IllegalArgumentException("Kullanıcı ve kullanıcı ID boş olamaz.");
        }
        users.put(user.getId(), user);
    }

    public User getUser(String userId) {
        return users.get(userId);
    }

    public Optional<User> findUserById(String userId) {
        return Optional.ofNullable(users.get(userId));
    }

    public User removeUser(String userId) {
        return users.remove(userId);
    }

    public boolean containsUser(String userId) {
        return users.containsKey(userId);
    }

    public Collection<User> getAllUsers() {
        return Collections.unmodifiableCollection(users.values());
    }

    public Map<String, User> getUsers() {
        return users;
    }

    // --- Desk Operations ---

    public void addDesk(Desk desk) {
        if (desk == null || desk.getDeskId() == null || desk.getDeskId().isBlank()) {
            throw new IllegalArgumentException("Çalışma masası ve masa ID boş olamaz.");
        }
        desks.put(desk.getDeskId(), desk);
    }

    public Desk getDesk(String deskId) {
        return desks.get(deskId);
    }

    public Optional<Desk> findDeskById(String deskId) {
        return Optional.ofNullable(desks.get(deskId));
    }

    public Desk removeDesk(String deskId) {
        return desks.remove(deskId);
    }

    public boolean containsDesk(String deskId) {
        return desks.containsKey(deskId);
    }

    public Collection<Desk> getAllDesks() {
        return Collections.unmodifiableCollection(desks.values());
    }

    public Map<String, Desk> getDesks() {
        return desks;
    }

    /**
     * Bellekteki tüm veri yapılarını temizler.
     */
    public void clear() {
        books.clear();
        users.clear();
        desks.clear();
    }
}
