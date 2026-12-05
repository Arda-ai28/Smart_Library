package com.smartlibrary.service;

import com.smartlibrary.model.Academic;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.Desk;
import com.smartlibrary.model.User;
import com.smartlibrary.repository.FileRepository;
import com.smartlibrary.repository.LibraryRepository;
import com.smartlibrary.service.exception.BookNotFoundException;
import com.smartlibrary.service.exception.BorrowLimitExceededException;
import com.smartlibrary.service.exception.BusinessRuleException;
import com.smartlibrary.service.exception.LibraryException;
import com.smartlibrary.service.exception.UserNotFoundException;
import com.smartlibrary.util.InputValidator;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Kitap kayıt, üye kayıt, ödünç alma, iade, arama ve {@link Book#getWaitList()} tabanlı
 * bekleme sırası iş kurallarını yöneten servis sınıfı.
 */
public class LibraryService implements LibraryOperations {

    public static final int STUDENT_BORROW_DAYS = 14;
    public static final int ACADEMIC_BORROW_DAYS = 30;
    public static final double STUDENT_DAILY_LATE_FEE = 2.0;
    public static final double ACADEMIC_DAILY_LATE_FEE = 1.0;

    private static final Locale TURKISH_LOCALE = Locale.forLanguageTag("tr");

    private final LibraryRepository repository;
    private final FileRepository fileRepository;
    private final Clock clock;
    private final Map<String, LoanRecord> loans = new HashMap<>();
    private ReservationOperations reservationOperations;

    public LibraryService(LibraryRepository repository) {
        this(repository, null, Clock.systemDefaultZone());
    }

    public LibraryService(FileRepository fileRepository) {
        this(Objects.requireNonNull(fileRepository, "FileRepository boş olamaz.").getRepository(),
                fileRepository,
                Clock.systemDefaultZone());
    }

    public LibraryService(LibraryRepository repository, FileRepository fileRepository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "LibraryRepository boş olamaz.");
        this.fileRepository = fileRepository;
        this.clock = Objects.requireNonNull(clock, "Clock nesnesi boş olamaz.");
    }

    public void attachReservationOperations(ReservationOperations reservationOperations) {
        this.reservationOperations = reservationOperations;
    }

    @Override
    public void registerBook(Book book) {
        if (book == null) {
            throw new BusinessRuleException("Kitap nesnesi boş olamaz.");
        }
        if (!InputValidator.isValidIsbn(book.getIsbn())) {
            throw new BusinessRuleException(
                    "ISBN tam olarak 13 haneli rakamdan oluşmalıdır (ör. 9780134685991)."
            );
        }
        if (InputValidator.isNullOrBlank(book.getTitle())) {
            throw new BusinessRuleException("Kitap başlığı boş olamaz.");
        }
        if (InputValidator.isNullOrBlank(book.getAuthor())) {
            throw new BusinessRuleException("Yazar adı boş olamaz.");
        }
        if (repository.containsBook(book.getIsbn())) {
            throw new BusinessRuleException("Bu ISBN ile kayıtlı bir kitap zaten var: " + book.getIsbn());
        }
        repository.addBook(book);
        persistIfConfigured();
    }

    @Override
    public void registerUser(User user) {
        if (user == null) {
            throw new BusinessRuleException("Üye nesnesi boş olamaz.");
        }
        if (InputValidator.isNullOrBlank(user.getId())) {
            throw new BusinessRuleException("Üye ID boş olamaz.");
        }
        if (InputValidator.isNullOrBlank(user.getName())) {
            throw new BusinessRuleException("Üye adı boş olamaz.");
        }
        if (!InputValidator.isValidEmail(user.getEmail())) {
            throw new BusinessRuleException(
                    "E-posta adresi " + InputValidator.DEFAULT_EMAIL_DOMAIN + " uzantılı geçerli bir adres olmalıdır."
            );
        }
        if (repository.containsUser(user.getId())) {
            throw new BusinessRuleException("Bu ID ile kayıtlı bir üye zaten var: " + user.getId());
        }
        repository.addUser(user);
        persistIfConfigured();
    }

    @Override
    public BorrowResult borrowBook(String userId, String isbn) {
        User user = findUserOrThrow(userId);
        Book book = findBookOrThrow(isbn);

        if (hasActiveLoanForBook(user.getId(), book.getIsbn())) {
            throw new BusinessRuleException("Bu kitabı zaten ödünç almış durumdasınız: " + book.getTitle());
        }

        List<LoanRecord> activeLoans = getActiveLoansForUserInternal(user.getId());
        if (activeLoans.size() >= user.getMaxBookLimit()) {
            throw new BorrowLimitExceededException(
                    getRoleLabel(user) + " maksimum ödünç limitine ulaştı ("
                            + activeLoans.size() + "/" + user.getMaxBookLimit() + ")."
            );
        }

        if (book.isAvailable()) {
            book.setAvailable(false);
            LoanRecord loan = createLoanRecord(book.getIsbn(), user);
            loans.put(loan.getLoanId(), loan);
            persistIfConfigured();

            return BorrowResult.borrowed(
                    loan,
                    "Kitap ödünç verildi. Son teslim tarihi: " + loan.getDueDate()
            );
        }

        boolean added = book.addToWaitList(user);
        if (!added) {
            throw new BusinessRuleException("Bu kitap için zaten bekleme listesindesiniz: " + book.getTitle());
        }

        int position = findWaitlistPosition(book, user);
        persistIfConfigured();

        return BorrowResult.waitlisted(
                position,
                "Kitap şu anda ödünçte. Bekleme sırasına eklendiniz (Sıranız: " + position + ")."
        );
    }

    @Override
    public ReturnResult returnBook(String userId, String isbn) {
        User user = findUserOrThrow(userId);
        Book book = findBookOrThrow(isbn);

        LoanRecord activeLoan = loans.values().stream()
                .filter(LoanRecord::isActive)
                .filter(loan -> loan.getUserId().equals(user.getId()) && loan.getIsbn().equals(book.getIsbn()))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException(
                        "Bu üyeye ait aktif ödünç kaydı bulunamadı (Üye: " + user.getId()
                                + ", ISBN: " + book.getIsbn() + ")."
                ));

        LocalDate today = LocalDate.now(clock);
        activeLoan.markReturned(today);

        long lateDays = Math.max(0L, ChronoUnit.DAYS.between(activeLoan.getDueDate(), today));
        double dailyFee = (user instanceof Academic) ? ACADEMIC_DAILY_LATE_FEE : STUDENT_DAILY_LATE_FEE;
        double lateFee = lateDays * dailyFee;

        book.setAvailable(true);
        LoanRecord autoAssignedLoan = assignNextEligibleFromWaitlist(book);
        persistIfConfigured();

        StringBuilder message = new StringBuilder("Kitap iade alındı.");
        if (lateDays > 0) {
            message.append(" Gecikme: ").append(lateDays).append(" gün (Ceza: ")
                    .append(String.format(Locale.ROOT, "%.2f", lateFee)).append(" TL).");
        }
        if (autoAssignedLoan != null) {
            message.append(" Bekleme sırasındaki üyeye otomatik atandı: ")
                    .append(autoAssignedLoan.getUserId()).append(".");
        }

        return new ReturnResult(activeLoan, lateDays, lateFee, autoAssignedLoan, message.toString());
    }

    @Override
    public List<User> getWaitlist(String isbn) {
        Book book = findBookOrThrow(isbn);
        return List.copyOf(book.getWaitList());
    }

    @Override
    public boolean leaveWaitlist(String userId, String isbn) {
        User user = findUserOrThrow(userId);
        Book book = findBookOrThrow(isbn);
        boolean removed = book.removeFromWaitList(user);
        if (removed) {
            persistIfConfigured();
        }
        return removed;
    }

    @Override
    public List<Book> searchBooks(String query) {
        Comparator<Book> byTitle = Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER);
        if (InputValidator.isNullOrBlank(query)) {
            return repository.getAllBooks().stream()
                    .sorted(byTitle)
                    .toList();
        }
        String needle = query.trim().toLowerCase(TURKISH_LOCALE);
        return repository.getAllBooks().stream()
                .filter(book -> matches(book.getIsbn(), needle)
                        || matches(book.getTitle(), needle)
                        || matches(book.getAuthor(), needle))
                .sorted(byTitle)
                .toList();
    }

    @Override
    public List<LoanRecord> getActiveLoansForUser(String userId) {
        User user = findUserOrThrow(userId);
        return getActiveLoansForUserInternal(user.getId());
    }

    @Override
    public List<LoanRecord> getAllActiveLoans() {
        return loans.values().stream()
                .filter(LoanRecord::isActive)
                .sorted(Comparator.comparing(LoanRecord::getDueDate).thenComparing(LoanRecord::getLoanId))
                .toList();
    }

    @Override
    public List<LoanRecord> getOverdueLoans() {
        LocalDate today = LocalDate.now(clock);
        return loans.values().stream()
                .filter(loan -> loan.isActive() && loan.getDueDate().isBefore(today))
                .sorted(Comparator.comparing(LoanRecord::getDueDate).thenComparing(LoanRecord::getLoanId))
                .toList();
    }

    @Override
    public LibrarySummary getSummary() {
        Collection<Book> allBooks = repository.getAllBooks();
        int availableBooks = (int) allBooks.stream().filter(Book::isAvailable).count();
        int totalWaitlistEntries = allBooks.stream().mapToInt(book -> book.getWaitList().size()).sum();
        int totalUsers = repository.getAllUsers().size();
        int activeLoans = getAllActiveLoans().size();
        int overdueLoans = getOverdueLoans().size();
        Collection<Desk> allDesks = repository.getAllDesks();
        int occupiedDesks = (int) allDesks.stream().filter(Desk::isOccupied).count();
        int activeReservations = (reservationOperations != null)
                ? reservationOperations.getAllActiveReservations().size()
                : occupiedDesks;

        return new LibrarySummary(
                allBooks.size(),
                availableBooks,
                totalUsers,
                activeLoans,
                overdueLoans,
                totalWaitlistEntries,
                allDesks.size(),
                occupiedDesks,
                activeReservations
        );
    }

    private LoanRecord assignNextEligibleFromWaitlist(Book book) {
        while (book.peekWaitList() != null) {
            User queuedUser = book.pollWaitList();
            if (queuedUser == null || queuedUser.getId() == null) {
                continue;
            }
            Optional<User> currentUserOpt = repository.findUserById(queuedUser.getId());
            if (currentUserOpt.isEmpty()) {
                continue;
            }
            User waitingUser = currentUserOpt.get();
            if (hasActiveLoanForBook(waitingUser.getId(), book.getIsbn())) {
                continue;
            }
            if (getActiveLoansForUserInternal(waitingUser.getId()).size() >= waitingUser.getMaxBookLimit()) {
                continue;
            }

            book.setAvailable(false);
            LoanRecord assigned = createLoanRecord(book.getIsbn(), waitingUser);
            loans.put(assigned.getLoanId(), assigned);
            return assigned;
        }
        return null;
    }

    private LoanRecord createLoanRecord(String isbn, User user) {
        LocalDate borrowDate = LocalDate.now(clock);
        int durationDays = (user instanceof Academic) ? ACADEMIC_BORROW_DAYS : STUDENT_BORROW_DAYS;
        LocalDate dueDate = borrowDate.plusDays(durationDays);
        String loanId = "LN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return new LoanRecord(loanId, isbn, user.getId(), borrowDate, dueDate);
    }

    private List<LoanRecord> getActiveLoansForUserInternal(String userId) {
        return loans.values().stream()
                .filter(loan -> loan.isActive() && loan.getUserId().equals(userId))
                .sorted(Comparator.comparing(LoanRecord::getDueDate).thenComparing(LoanRecord::getLoanId))
                .toList();
    }

    private boolean hasActiveLoanForBook(String userId, String isbn) {
        return loans.values().stream()
                .anyMatch(loan -> loan.isActive()
                        && loan.getUserId().equals(userId)
                        && loan.getIsbn().equals(isbn));
    }

    private int findWaitlistPosition(Book book, User user) {
        int index = 0;
        for (User queued : book.getWaitList()) {
            index++;
            if (Objects.equals(queued, user)) {
                return index;
            }
        }
        return book.getWaitList().size();
    }

    private User findUserOrThrow(String userId) {
        if (InputValidator.isNullOrBlank(userId)) {
            throw new BusinessRuleException("Üye ID boş olamaz.");
        }
        String normalized = userId.trim();
        return repository.findUserById(normalized)
                .orElseThrow(() -> new UserNotFoundException(normalized));
    }

    private Book findBookOrThrow(String isbn) {
        if (InputValidator.isNullOrBlank(isbn)) {
            throw new BusinessRuleException("ISBN boş olamaz.");
        }
        String normalized = isbn.trim();
        return repository.findBookByIsbn(normalized)
                .orElseThrow(() -> new BookNotFoundException(normalized));
    }

    private String getRoleLabel(User user) {
        return (user instanceof Academic) ? "Akademisyen" : "Öğrenci";
    }

    private boolean matches(String value, String needle) {
        return value != null && value.toLowerCase(TURKISH_LOCALE).contains(needle);
    }

    private void persistIfConfigured() {
        if (fileRepository != null) {
            try {
                fileRepository.saveData(repository);
            } catch (IOException e) {
                throw new LibraryException("Veriler CSV dosyalarına kaydedilemedi: " + e.getMessage(), e);
            }
        }
    }
}
