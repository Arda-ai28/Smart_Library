package com.smartlibrary.repository;

import com.smartlibrary.model.Academic;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.Desk;
import com.smartlibrary.model.Student;
import com.smartlibrary.model.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Kitap, kullanıcı ve masa verilerini CSV dosyalarına (books.csv, users.csv, desks.csv)
 * UTF-8 formatında kaydeden ve başlangıçta HashMap yapılarına geri yükleyen sınıf.
 */
public class FileRepository {
    public static final String BOOKS_FILE = "books.csv";
    public static final String USERS_FILE = "users.csv";
    public static final String DESKS_FILE = "desks.csv";

    private static final String USERS_HEADER = "id,type,name,email";
    private static final String BOOKS_HEADER = "isbn,title,author,isAvailable,waitListUserIds";
    private static final String DESKS_HEADER = "deskId,floor,hasPowerOutlet,isOccupied";
    private static final String WAITLIST_DELIMITER = ";";

    private final Path dataDirectory;
    private final LibraryRepository repository;

    public FileRepository() {
        this(Paths.get("data"), new LibraryRepository());
    }

    public FileRepository(Path dataDirectory) {
        this(dataDirectory, new LibraryRepository());
    }

    public FileRepository(Path dataDirectory, LibraryRepository repository) {
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "Veri dizini null olamaz.");
        this.repository = Objects.requireNonNull(repository, "LibraryRepository null olamaz.");
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public LibraryRepository getRepository() {
        return repository;
    }

    public Map<String, Book> getBooks() {
        return repository.getBooks();
    }

    public Map<String, User> getUsers() {
        return repository.getUsers();
    }

    public Map<String, Desk> getDesks() {
        return repository.getDesks();
    }

    /**
     * Bu sınıfın yönettiği dahili LibraryRepository verilerini CSV dosyalarına kaydeder.
     */
    public void saveData() throws IOException {
        saveData(this.repository);
    }

    /**
     * Verilen LibraryRepository içindeki tüm verileri books.csv, users.csv ve desks.csv dosyalarına yazar.
     */
    public void saveData(LibraryRepository targetRepository) throws IOException {
        Objects.requireNonNull(targetRepository, "Kaydedilecek repository null olamaz.");
        Files.createDirectories(dataDirectory);
        saveUsers(targetRepository.getUsers());
        saveBooks(targetRepository.getBooks());
        saveDesks(targetRepository.getDesks());
    }

    /**
     * CSV dosyalarındaki verileri bu sınıfın yönettiği dahili LibraryRepository içine yükler.
     */
    public void loadData() throws IOException {
        loadData(this.repository);
    }

    /**
     * CSV dosyalarındaki verileri verilen LibraryRepository içindeki HashMap yapılarına yükler.
     * Kitap bekleme listelerindeki kullanıcı referanslarını eşleştirebilmek için önce users.csv okunur.
     */
    public void loadData(LibraryRepository targetRepository) throws IOException {
        Objects.requireNonNull(targetRepository, "Yüklenecek repository null olamaz.");
        targetRepository.clear();
        loadUsers(targetRepository.getUsers());
        loadBooks(targetRepository.getBooks(), targetRepository.getUsers());
        loadDesks(targetRepository.getDesks());
    }

    public void saveUsers(Map<String, User> users) throws IOException {
        Files.createDirectories(dataDirectory);
        Path usersPath = dataDirectory.resolve(USERS_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(usersPath, StandardCharsets.UTF_8)) {
            writer.write(USERS_HEADER);
            writer.newLine();
            for (User user : users.values()) {
                writer.write(toCsvRow(
                        user.getId(),
                        user.getUserType(),
                        user.getName(),
                        user.getEmail()
                ));
                writer.newLine();
            }
        }
    }

    public void loadUsers(Map<String, User> users) throws IOException {
        Path usersPath = dataDirectory.resolve(USERS_FILE);
        if (!Files.exists(usersPath)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(usersPath, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // Header satırını atla
            if (line == null) {
                return;
            }
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> fields = parseCsvRow(line);
                if (fields.size() < 4) {
                    continue;
                }
                String id = fields.get(0);
                String type = fields.get(1);
                String name = fields.get(2);
                String email = fields.get(3);

                User user = createUserByType(type, id, name, email);
                if (user != null) {
                    users.put(user.getId(), user);
                }
            }
        }
    }

    public void saveBooks(Map<String, Book> books) throws IOException {
        Files.createDirectories(dataDirectory);
        Path booksPath = dataDirectory.resolve(BOOKS_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(booksPath, StandardCharsets.UTF_8)) {
            writer.write(BOOKS_HEADER);
            writer.newLine();
            for (Book book : books.values()) {
                String waitListIds = book.getWaitList().stream()
                        .map(User::getId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(WAITLIST_DELIMITER));
                writer.write(toCsvRow(
                        book.getIsbn(),
                        book.getTitle(),
                        book.getAuthor(),
                        String.valueOf(book.isAvailable()),
                        waitListIds
                ));
                writer.newLine();
            }
        }
    }

    public void loadBooks(Map<String, Book> books, Map<String, User> users) throws IOException {
        Path booksPath = dataDirectory.resolve(BOOKS_FILE);
        if (!Files.exists(booksPath)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(booksPath, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // Header satırını atla
            if (line == null) {
                return;
            }
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> fields = parseCsvRow(line);
                if (fields.size() < 4) {
                    continue;
                }
                String isbn = fields.get(0);
                String title = fields.get(1);
                String author = fields.get(2);
                boolean isAvailable = Boolean.parseBoolean(fields.get(3));

                Book book = new Book(isbn, title, author, isAvailable);
                if (fields.size() >= 5 && !fields.get(4).isBlank()) {
                    String[] waitListIds = fields.get(4).split(WAITLIST_DELIMITER);
                    for (String userId : waitListIds) {
                        User waitingUser = users.get(userId.trim());
                        if (waitingUser != null) {
                            book.addToWaitList(waitingUser);
                        }
                    }
                }
                books.put(book.getIsbn(), book);
            }
        }
    }

    public void saveDesks(Map<String, Desk> desks) throws IOException {
        Files.createDirectories(dataDirectory);
        Path desksPath = dataDirectory.resolve(DESKS_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(desksPath, StandardCharsets.UTF_8)) {
            writer.write(DESKS_HEADER);
            writer.newLine();
            for (Desk desk : desks.values()) {
                writer.write(toCsvRow(
                        desk.getDeskId(),
                        String.valueOf(desk.getFloor()),
                        String.valueOf(desk.hasPowerOutlet()),
                        String.valueOf(desk.isOccupied())
                ));
                writer.newLine();
            }
        }
    }

    public void loadDesks(Map<String, Desk> desks) throws IOException {
        Path desksPath = dataDirectory.resolve(DESKS_FILE);
        if (!Files.exists(desksPath)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(desksPath, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // Header satırını atla
            if (line == null) {
                return;
            }
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> fields = parseCsvRow(line);
                if (fields.size() < 4) {
                    continue;
                }
                String deskId = fields.get(0);
                int floor = Integer.parseInt(fields.get(1).trim());
                boolean hasPowerOutlet = Boolean.parseBoolean(fields.get(2).trim());
                boolean isOccupied = Boolean.parseBoolean(fields.get(3).trim());

                Desk desk = new Desk(deskId, floor, hasPowerOutlet, isOccupied);
                desks.put(desk.getDeskId(), desk);
            }
        }
    }

    private User createUserByType(String type, String id, String name, String email) {
        if (Student.USER_TYPE.equalsIgnoreCase(type)) {
            return new Student(id, name, email);
        }
        if (Academic.USER_TYPE.equalsIgnoreCase(type)) {
            return new Academic(id, name, email);
        }
        return null;
    }

    private static String toCsvRow(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsvField(values[i]));
        }
        return sb.toString();
    }

    private static String escapeCsvField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static List<String> parseCsvRow(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    result.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }
        result.add(current.toString());
        return result;
    }
}
