package com.smartlibrary.ui;

import com.smartlibrary.model.Academic;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.Desk;
import com.smartlibrary.model.Student;
import com.smartlibrary.model.User;
import com.smartlibrary.repository.LibraryRepository;
import com.smartlibrary.service.BorrowResult;
import com.smartlibrary.service.DeskReservation;
import com.smartlibrary.service.LibraryService;
import com.smartlibrary.service.LibrarySummary;
import com.smartlibrary.service.LoanRecord;
import com.smartlibrary.service.ReservationService;
import com.smartlibrary.service.ReturnResult;
import com.smartlibrary.service.exception.LibraryException;
import com.smartlibrary.util.InputValidator;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Scanner;

/**
 * SmartLibrary Türkçe konsol kullanıcı arayüzü.
 */
public class ConsoleUi {

    private static final Locale TURKISH_LOCALE = Locale.forLanguageTag("tr");

    private final LibraryRepository repository;
    private final LibraryService libraryService;
    private final ReservationService reservationService;
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleUi(LibraryRepository repository,
                     LibraryService libraryService,
                     ReservationService reservationService,
                     Scanner scanner,
                     PrintStream out) {
        this.repository = Objects.requireNonNull(repository, "LibraryRepository boş olamaz.");
        this.libraryService = Objects.requireNonNull(libraryService, "LibraryService boş olamaz.");
        this.reservationService = Objects.requireNonNull(reservationService, "ReservationService boş olamaz.");
        this.scanner = Objects.requireNonNull(scanner, "Scanner boş olamaz.");
        this.out = Objects.requireNonNull(out, "PrintStream boş olamaz.");
    }

    public void start() {
        out.println("=================================================================");
        out.println("   SmartLibrary - Akıllı Kütüphane ve Çalışma Salonu Sistemi     ");
        out.println("=================================================================");

        boolean running = true;
        while (running) {
            printMenu();
            if (!scanner.hasNextLine()) {
                out.println("Girdi akışı sonlandı. Çıkış yapılıyor...");
                break;
            }
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> listBooks();
                    case "2" -> searchBooks();
                    case "3" -> borrowBook();
                    case "4" -> returnBook();
                    case "5" -> manageWaitlist();
                    case "6" -> listAndFindDesks();
                    case "7" -> reserveDesk();
                    case "8" -> manageReservations();
                    case "9" -> manageUsers();
                    case "10" -> showReportsAndSummary();
                    case "11" -> addBook();
                    case "0" -> {
                        running = false;
                        out.println("SmartLibrary kapatılıyor. İyi çalışmalar!");
                    }
                    default -> out.println("[UYARI] Geçersiz seçim. Lütfen 0-11 arasında bir değer girin.");
                }
            } catch (LibraryException | IllegalArgumentException ex) {
                out.println("[HATA] " + ex.getMessage());
            } catch (Exception ex) {
                out.println("[HATA] Beklenmeyen bir durum oluştu: " + ex.getMessage());
            }
        }
    }

    private void printMenu() {
        out.println();
        out.println("--- ANA MENÜ ----------------------------------------------------");
        out.println(" 1. Kitapları Listele");
        out.println(" 2. Kitap Ara");
        out.println(" 3. Kitap Ödünç Al (veya Bekleme Sırasına Gir)");
        out.println(" 4. Kitap İade Et");
        out.println(" 5. Kitap Bekleme Listesini Görüntüle / Sıradan Ayrıl");
        out.println(" 6. Çalışma Masalarını Listele & Müsait Masa Bul");
        out.println(" 7. Masa Rezerve Et");
        out.println(" 8. Rezervasyonlarımı Görüntüle / İptal Et");
        out.println(" 9. Üyeleri Listele & Yeni Üye Ekle");
        out.println("10. Üye Ödünç Durumu, Geciken Kitaplar & Sistem Özeti");
        out.println("11. Yeni Kitap Ekle");
        out.println(" 0. Çıkış");
        out.print("Seçiminiz: ");
    }

    private void listBooks() {
        List<Book> books = repository.getAllBooks().stream()
                .sorted(Comparator.comparing(Book::getIsbn))
                .toList();
        printBookTable(books, "TÜM KİTAPLAR");
    }

    private void searchBooks() {
        String query = readLine("Arama metni (ISBN / Başlık / Yazar): ");
        List<Book> matches = libraryService.searchBooks(query);
        printBookTable(matches, "ARAMA SONUÇLARI");
    }

    private void borrowBook() {
        String userId = readNonBlank("Üye ID (ör. U-101): ");
        String isbn = readNonBlank("ISBN (13 hane, ör. 9780201633610): ");
        BorrowResult result = libraryService.borrowBook(userId, isbn);
        out.println("[BİLGİ] " + result.getMessage());
        if (result.isBorrowed() && result.getLoanRecord() != null) {
            LoanRecord loan = result.getLoanRecord();
            out.println("   Ödünç Kayıt ID: " + loan.getLoanId()
                    + " | Ödünç Tarihi: " + loan.getBorrowDate()
                    + " | Son Teslim: " + loan.getDueDate());
        } else if (result.isWaitlisted()) {
            out.println("   Bekleme Sıranız: #" + result.getWaitlistPosition());
        }
    }

    private void returnBook() {
        String userId = readNonBlank("Üye ID (ör. U-101): ");
        String isbn = readNonBlank("İade Edilecek ISBN: ");
        ReturnResult result = libraryService.returnBook(userId, isbn);
        out.println("[BİLGİ] " + result.getMessage());
        if (result.getAutoAssignedLoan() != null) {
            LoanRecord nextLoan = result.getAutoAssignedLoan();
            out.println("   Otomatik Atanan Ödünç Kaydı: " + nextLoan.getLoanId()
                    + " | Yeni Üye: " + nextLoan.getUserId()
                    + " | Son Teslim: " + nextLoan.getDueDate());
        }
    }

    private void manageWaitlist() {
        String isbn = readNonBlank("ISBN (ör. 9780201633610): ");
        List<User> waitList = libraryService.getWaitlist(isbn);
        if (waitList.isEmpty()) {
            out.println("[BİLGİ] Bu kitap için bekleme listesi boş (ISBN: " + isbn + ").");
            return;
        }
        out.println("--- BEKLEME LİSTESİ (" + isbn + ") ---");
        for (int i = 0; i < waitList.size(); i++) {
            User waitingUser = waitList.get(i);
            out.printf(Locale.ROOT, "%2d. %-8s | %-25s | %-10s | %s%n",
                    i + 1,
                    waitingUser.getId(),
                    truncate(waitingUser.getName(), 25),
                    waitingUser.getUserType(),
                    waitingUser.getEmail());
        }

        String choice = readLine("Bekleme sırasından ayrılmak istiyor musunuz? (E/H): ");
        if ("E".equalsIgnoreCase(choice) || "EVET".equalsIgnoreCase(choice)) {
            String userId = readNonBlank("Sıradan çıkacak Üye ID: ");
            boolean removed = libraryService.leaveWaitlist(userId, isbn);
            if (removed) {
                out.println("[BİLGİ] " + userId + " bekleme listesinden çıkarıldı.");
            } else {
                out.println("[UYARI] " + userId + " bu kitabın bekleme listesinde bulunamadı.");
            }
        }
    }

    private void listAndFindDesks() {
        List<Desk> allDesks = repository.getAllDesks().stream()
                .sorted(Comparator.comparing(Desk::getDeskId))
                .toList();
        printDeskTable(allDesks, "TÜM ÇALIŞMA MASALARI");

        String filterChoice = readLine("Tarih ve saat aralığına göre müsait masa aramak ister misiniz? (E/H): ");
        if (!"E".equalsIgnoreCase(filterChoice) && !"EVET".equalsIgnoreCase(filterChoice)) {
            return;
        }

        LocalDate date = readDate("Tarih (yyyy-AA-gg, boş = bugün): ", LocalDate.now());
        LocalTime startTime = readTime("Başlangıç Saati (SS:dd, ör. 10:00): ");
        LocalTime endTime = readTime("Bitiş Saati (SS:dd, ör. 12:00): ");
        Integer floorFilter = readOptionalInt("Kat numarası filtresi (boş = tüm katlar): ");
        Boolean powerFilter = readOptionalBoolean("Priz zorunlu mu? (E=Evet / Boş=Fark etmez): ");

        List<Desk> available = reservationService.findAvailableDesks(
                date, startTime, endTime, floorFilter, powerFilter);
        printDeskTable(available, "MÜSAİT MASALAR (" + date + " " + startTime + "-" + endTime + ")");
    }

    private void reserveDesk() {
        String userId = readNonBlank("Üye ID (ör. U-101): ");
        String deskId = readNonBlank("Masa ID (ör. D-101): ");
        LocalDate date = readDate("Tarih (yyyy-AA-gg, boş = bugün): ", LocalDate.now());
        LocalTime startTime = readTime("Başlangıç Saati (SS:dd, ör. 10:00): ");
        LocalTime endTime = readTime("Bitiş Saati (SS:dd, ör. 12:00): ");

        DeskReservation reservation = reservationService.reserveDesk(userId, deskId, date, startTime, endTime);
        out.println("[BİLGİ] Masa rezervasyonu oluşturuldu!");
        out.println("   Rezervasyon ID: " + reservation.getReservationId()
                + " | Masa: " + reservation.getDeskId()
                + " | Tarih: " + reservation.getDate()
                + " | Saat: " + reservation.getStartTime() + "-" + reservation.getEndTime());
    }

    private void manageReservations() {
        out.println("1. Üyeye Ait Aktif Rezervasyonları Listele & İptal Et");
        out.println("2. Tüm Aktif Rezervasyonları Listele");
        String sub = readLine("Seçiminiz: ");
        if ("2".equals(sub)) {
            List<DeskReservation> allActive = reservationService.getAllActiveReservations();
            printReservationTable(allActive, "TÜM AKTİF REZERVASYONLAR");
            return;
        }

        String userId = readNonBlank("Üye ID: ");
        List<DeskReservation> userReservations = reservationService.getUserActiveReservations(userId);
        printReservationTable(userReservations, userId + " AKTİF REZERVASYONLARI");
        if (userReservations.isEmpty()) {
            return;
        }

        String cancelChoice = readLine("Rezervasyon iptal etmek istiyor musunuz? (E/H): ");
        if ("E".equalsIgnoreCase(cancelChoice) || "EVET".equalsIgnoreCase(cancelChoice)) {
            String reservationId = readNonBlank("İptal Edilecek Rezervasyon ID: ");
            reservationService.cancelReservation(reservationId, userId);
            out.println("[BİLGİ] Rezervasyon iptal edildi: " + reservationId);
        }
    }

    private void manageUsers() {
        List<User> users = repository.getAllUsers().stream()
                .sorted(Comparator.comparing(User::getId))
                .toList();
        out.println("--- KAYITLI ÜYELER ---");
        if (users.isEmpty()) {
            out.println("(Kayıtlı üye yok)");
        } else {
            out.printf(Locale.ROOT, "%-8s | %-24s | %-10s | %-28s | %-5s%n",
                    "ID", "Ad Soyad", "Tip", "E-posta", "Limit");
            out.println("-".repeat(86));
            for (User u : users) {
                out.printf(Locale.ROOT, "%-8s | %-24s | %-10s | %-28s | %2d%n",
                        u.getId(),
                        truncate(u.getName(), 24),
                        u.getUserType(),
                        truncate(u.getEmail(), 28),
                        u.getMaxBookLimit());
            }
        }

        String addChoice = readLine("Yeni üye eklemek ister misiniz? (E/H): ");
        if (!"E".equalsIgnoreCase(addChoice) && !"EVET".equalsIgnoreCase(addChoice)) {
            return;
        }

        String type = readNonBlank("Üye Tipi (1=Öğrenci, 2=Akademisyen): ");
        String id = readNonBlank("Üye ID (ör. U-105): ");
        String name = readNonBlank("Ad Soyad: ");
        String email = readNonBlank("E-posta (" + InputValidator.DEFAULT_EMAIL_DOMAIN + "): ");

        User newUser;
        if ("1".equals(type)) {
            newUser = new Student(id, name, email);
        } else if ("2".equals(type)) {
            newUser = new Academic(id, name, email);
        } else {
            out.println("[UYARI] Geçersiz üye tipi. Yalnızca 1 veya 2 seçilebilir.");
            return;
        }
        libraryService.registerUser(newUser);
        out.println("[BİLGİ] Yeni üye kaydedildi: " + newUser.getName() + " (" + newUser.getUserType() + ")");
    }

    private void showReportsAndSummary() {
        LibrarySummary summary = libraryService.getSummary();
        out.println("--- SİSTEM ÖZETİ ---");
        out.println("Toplam Kitap Sayısı    : " + summary.getTotalBooks()
                + " (Müsait: " + summary.getAvailableBooks() + ")");
        out.println("Kayıtlı Üye Sayısı     : " + summary.getTotalUsers());
        out.println("Aktif Ödünç Sayısı     : " + summary.getActiveLoanCount()
                + " (Geciken: " + summary.getOverdueLoanCount() + ")");
        out.println("Bekleme Listesi Talebi : " + summary.getTotalWaitlistEntries());
        out.println("Toplam Masa Sayısı     : " + summary.getTotalDesks()
                + " (Dolu: " + summary.getOccupiedDesks()
                + ", Aktif Rezervasyon: " + summary.getActiveReservationCount() + ")");

        List<LoanRecord> overdue = libraryService.getOverdueLoans();
        if (!overdue.isEmpty()) {
            out.println();
            out.println("--- GECİKEN ÖDÜNÇ KAYITLARI ---");
            for (LoanRecord loan : overdue) {
                out.println("  " + loan.getLoanId() + " | ISBN: " + loan.getIsbn()
                        + " | Üye: " + loan.getUserId() + " | Son Teslim: " + loan.getDueDate());
            }
        }

        String userQuery = readLine("Üye ödünç kayıtlarını görmek için Üye ID girin (boş = geç): ");
        if (InputValidator.isNotBlank(userQuery)) {
            List<LoanRecord> userLoans = libraryService.getActiveLoansForUser(userQuery);
            out.println("--- " + userQuery.trim() + " AKTİF ÖDÜNÇ KİTAPLARI ---");
            if (userLoans.isEmpty()) {
                out.println("(Aktif ödünç kitap yok)");
            } else {
                for (LoanRecord loan : userLoans) {
                    String title = repository.findBookByIsbn(loan.getIsbn())
                            .map(Book::getTitle)
                            .orElse(loan.getIsbn());
                    out.println("  " + loan.getLoanId() + " | " + loan.getIsbn() + " - " + title
                            + " | Ödünç: " + loan.getBorrowDate() + " | Son Teslim: " + loan.getDueDate());
                }
            }
        }
    }

    private void addBook() {
        String isbn = readNonBlank("ISBN (13 haneli rakam): ");
        String title = readNonBlank("Kitap Başlığı: ");
        String author = readNonBlank("Yazar: ");

        Book book = new Book(isbn, title, author);
        libraryService.registerBook(book);
        out.println("[BİLGİ] Kitap kütüphaneye eklendi: " + book.getTitle() + " (" + book.getIsbn() + ")");
    }

    private void printBookTable(List<Book> books, String header) {
        out.println("--- " + header + " ---");
        if (books.isEmpty()) {
            out.println("(Kayıt bulunamadı)");
            return;
        }
        out.printf(Locale.ROOT, "%-15s | %-34s | %-20s | %-10s | %-8s%n",
                "ISBN", "Başlık", "Yazar", "Durum", "Bekleyen");
        out.println("-".repeat(98));
        for (Book b : books) {
            out.printf(Locale.ROOT, "%-15s | %-34s | %-20s | %-10s | %d%n",
                    b.getIsbn(),
                    truncate(b.getTitle(), 34),
                    truncate(b.getAuthor(), 20),
                    b.isAvailable() ? "Müsait" : "Ödünçte",
                    b.getWaitList().size());
        }
    }

    private void printDeskTable(List<Desk> desks, String header) {
        out.println("--- " + header + " ---");
        if (desks.isEmpty()) {
            out.println("(Uygun masa bulunamadı)");
            return;
        }
        out.printf(Locale.ROOT, "%-7s | %-5s | %-8s | %-10s%n",
                "Masa", "Kat", "Priz", "Durum");
        out.println("-".repeat(39));
        for (Desk d : desks) {
            out.printf(Locale.ROOT, "%-7s | %-5d | %-8s | %-10s%n",
                    d.getDeskId(),
                    d.getFloor(),
                    d.hasPowerOutlet() ? "Var" : "Yok",
                    d.isOccupied() ? "Dolu" : "Müsait");
        }
    }

    private void printReservationTable(List<DeskReservation> reservations, String header) {
        out.println("--- " + header + " ---");
        if (reservations.isEmpty()) {
            out.println("(Aktif rezervasyon bulunamadı)");
            return;
        }
        out.printf(Locale.ROOT, "%-13s | %-7s | %-8s | %-10s | %-11s%n",
                "Rez. ID", "Masa", "Üye", "Tarih", "Saat");
        out.println("-".repeat(59));
        for (DeskReservation r : reservations) {
            out.printf(Locale.ROOT, "%-13s | %-7s | %-8s | %-10s | %s-%s%n",
                    r.getReservationId(),
                    r.getDeskId(),
                    r.getUserId(),
                    r.getDate(),
                    r.getStartTime(),
                    r.getEndTime());
        }
    }

    private String readLine(String prompt) {
        out.print(prompt);
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine().trim();
    }

    private String readNonBlank(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (!line.isEmpty()) {
                return line;
            }
            if (!scanner.hasNextLine()) {
                throw new IllegalArgumentException("Girdi beklenirken akış sonlandı.");
            }
            out.println("[UYARI] Bu alan boş bırakılamaz.");
        }
    }

    private Integer readOptionalInt(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            if (raw.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException ex) {
                out.println("[UYARI] Geçerli bir tam sayı girin veya boş bırakın.");
            }
        }
    }

    private LocalDate readDate(String prompt, LocalDate defaultDate) {
        while (true) {
            String raw = readLine(prompt);
            if (raw.isEmpty() && defaultDate != null) {
                return defaultDate;
            }
            try {
                return LocalDate.parse(raw);
            } catch (DateTimeParseException ex) {
                out.println("[UYARI] Geçersiz tarih formatı. Örnek: 2026-12-05");
            }
        }
    }

    private LocalTime readTime(String prompt) {
        while (true) {
            String raw = readNonBlank(prompt);
            try {
                return LocalTime.parse(raw);
            } catch (DateTimeParseException ex) {
                out.println("[UYARI] Geçersiz saat formatı. Örnek: 10:00");
            }
        }
    }

    private Boolean readOptionalBoolean(String prompt) {
        String raw = readLine(prompt);
        if (raw.isEmpty()) {
            return null;
        }
        String normalized = raw.toUpperCase(TURKISH_LOCALE);
        if ("E".equals(normalized) || "EVET".equals(normalized)) {
            return Boolean.TRUE;
        }
        if ("H".equals(normalized) || "HAYIR".equals(normalized)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text == null ? "" : text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }
}
