package com.smartlibrary.service;

import com.smartlibrary.model.Academic;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.Desk;
import com.smartlibrary.model.Student;
import com.smartlibrary.model.User;
import com.smartlibrary.repository.FileRepository;
import com.smartlibrary.repository.LibraryRepository;
import com.smartlibrary.service.exception.BookNotFoundException;
import com.smartlibrary.service.exception.BorrowLimitExceededException;
import com.smartlibrary.service.exception.BusinessRuleException;
import com.smartlibrary.service.exception.DeskUnavailableException;
import com.smartlibrary.service.exception.UserNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SmartLibrary Entegre Servis ve Kalıcılık Testleri")
class LibraryTest {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final Instant INITIAL_INSTANT = Instant.parse("2026-12-05T07:00:00Z"); // 10:00 TRT

    @TempDir
    Path tempDir;

    private MutableTestClock testClock;
    private FileRepository fileRepository;
    private LibraryRepository repository;
    private LibraryService libraryService;
    private ReservationService reservationService;

    private Student studentAli;
    private Student studentAyse;
    private Academic academicMehmet;

    private Book book1;
    private Book book2;
    private Book book3;
    private Book book4;
    private Book book5;
    private Book book6;

    private Desk desk1Floor1Power;
    private Desk desk2Floor2NoPower;
    private Desk desk3Occupied;

    @BeforeEach
    void setUp() {
        testClock = new MutableTestClock(INITIAL_INSTANT, ISTANBUL);
        fileRepository = new FileRepository(tempDir);
        repository = fileRepository.getRepository();
        libraryService = new LibraryService(repository, fileRepository, testClock);
        reservationService = new ReservationService(repository, fileRepository, testClock);
        libraryService.attachReservationOperations(reservationService);

        studentAli = new Student("U-1", "Ali Yılmaz", "ali@klu.edu.tr");
        studentAyse = new Student("U-2", "Ayşe Demir", "ayse@klu.edu.tr");
        academicMehmet = new Academic("U-3", "Dr. Mehmet Kaya", "mehmet@klu.edu.tr");

        libraryService.registerUser(studentAli);
        libraryService.registerUser(studentAyse);
        libraryService.registerUser(academicMehmet);

        book1 = new Book("9780134685991", "Effective Java", "Joshua Bloch");
        book2 = new Book("9780132350884", "İleri Veri Yapıları", "Thomas Cormen");
        book3 = new Book("9780201633610", "Design Patterns", "Erich Gamma");
        book4 = new Book("9780134494166", "Clean Architecture", "Robert C. Martin");
        book5 = new Book("9781492040347", "Designing Data-Intensive Applications", "Martin Kleppmann");
        book6 = new Book("9780321356680", "Java Concurrency in Practice", "Brian Goetz");

        libraryService.registerBook(book1);
        libraryService.registerBook(book2);
        libraryService.registerBook(book3);
        libraryService.registerBook(book4);
        libraryService.registerBook(book5);
        libraryService.registerBook(book6);

        desk1Floor1Power = new Desk("D-1", 1, true);
        desk2Floor2NoPower = new Desk("D-2", 2, false);
        desk3Occupied = new Desk("D-3", 2, true, true);

        reservationService.registerDesk(desk1Floor1Power);
        reservationService.registerDesk(desk2Floor2NoPower);
        reservationService.registerDesk(desk3Occupied);
    }

    @Nested
    @DisplayName("1. Kitap Ödünç Alma, Rol Limitleri ve Doğrulama")
    class BorrowingAndValidationTests {

        @Test
        @DisplayName("Öğrenci kitabı ödünç aldığında müsaitlik false olur ve 14 gün süre atanır")
        void studentBorrowsBookSuccessfully() {
            BorrowResult result = libraryService.borrowBook("U-1", book1.getIsbn());

            assertTrue(result.isBorrowed());
            assertFalse(result.isWaitlisted());
            assertNotNull(result.getLoanRecord());
            assertEquals(LocalDate.of(2026, 12, 5), result.getLoanRecord().getBorrowDate());
            assertEquals(LocalDate.of(2026, 12, 19), result.getLoanRecord().getDueDate());
            assertFalse(repository.findBookByIsbn(book1.getIsbn()).orElseThrow().isAvailable());
        }

        @Test
        @DisplayName("Öğrenci en fazla 3 kitap ödünç alabilir, 4. kitapta limit istisnası fırlatılır")
        void studentCannotExceedMaxLimitOfThree() {
            libraryService.borrowBook("U-1", book1.getIsbn());
            libraryService.borrowBook("U-1", book2.getIsbn());
            libraryService.borrowBook("U-1", book3.getIsbn());

            assertThrows(BorrowLimitExceededException.class,
                    () -> libraryService.borrowBook("U-1", book4.getIsbn()));
        }

        @Test
        @DisplayName("Akademisyen en fazla 5 kitap ödünç alabilir ve 30 gün süre alır; 6. kitap reddedilir")
        void academicLimitIsFiveWithThirtyDayDuration() {
            libraryService.borrowBook("U-3", book1.getIsbn());
            libraryService.borrowBook("U-3", book2.getIsbn());
            libraryService.borrowBook("U-3", book3.getIsbn());
            libraryService.borrowBook("U-3", book4.getIsbn());
            BorrowResult fifth = libraryService.borrowBook("U-3", book5.getIsbn());

            assertTrue(fifth.isBorrowed());
            assertEquals(5, libraryService.getActiveLoansForUser("U-3").size());
            assertEquals(LocalDate.of(2027, 1, 4), fifth.getLoanRecord().getDueDate());

            assertThrows(BorrowLimitExceededException.class,
                    () -> libraryService.borrowBook("U-3", book6.getIsbn()));
        }

        @Test
        @DisplayName("Aynı kullanıcı aynı kitabı aynı anda iki kez ödünç alamaz")
        void sameUserCannotBorrowSameBookTwice() {
            libraryService.borrowBook("U-1", book1.getIsbn());

            assertThrows(BusinessRuleException.class,
                    () -> libraryService.borrowBook("U-1", book1.getIsbn()));
        }

        @Test
        @DisplayName("Var olmayan üye veya ISBN için uygun NotFound istisnası fırlatılır")
        void missingUserOrBookThrowsNotFound() {
            assertThrows(UserNotFoundException.class,
                    () -> libraryService.borrowBook("YOK-99", book1.getIsbn()));
            assertThrows(BookNotFoundException.class,
                    () -> libraryService.borrowBook("U-1", "9999999999999"));
        }

        @Test
        @DisplayName("InputValidator geçersiz ISBN ve @klu.edu.tr dışı e-postayı reddeder")
        void validatorRejectsInvalidIsbnAndNonInstitutionalEmail() {
            assertThrows(BusinessRuleException.class,
                    () -> libraryService.registerBook(new Book("12345", "Hatalı Kitap", "Yazar")));

            assertThrows(BusinessRuleException.class,
                    () -> libraryService.registerUser(new Student("U-99", "Test Öğrenci", "test@gmail.com")));
        }
    }

    @Nested
    @DisplayName("2. FIFO Bekleme Listesi (Book.waitList), İade ve Gecikme Cezası")
    class WaitlistAndReturnTests {

        @Test
        @DisplayName("Ödünçteki kitap istendiğinde bekleme sırasına ekler ve mükerrer girişi engeller")
        void unavailableBookAddsToWaitlistAndPreventsDuplicate() {
            libraryService.borrowBook("U-1", book1.getIsbn());

            BorrowResult waitResult = libraryService.borrowBook("U-2", book1.getIsbn());
            assertFalse(waitResult.isBorrowed());
            assertTrue(waitResult.isWaitlisted());
            assertEquals(1, waitResult.getWaitlistPosition());
            assertEquals(1, book1.getWaitList().size());

            assertThrows(BusinessRuleException.class,
                    () -> libraryService.borrowBook("U-2", book1.getIsbn()));
        }

        @Test
        @DisplayName("Bekleme listesi FIFO sırasını korur ve iadelerde sıradaki üyeye otomatik atar")
        void waitlistPreservesFifoOrderOnReturns() {
            Student studentCan = new Student("U-4", "Can Berk", "can@klu.edu.tr");
            libraryService.registerUser(studentCan);

            // U-1 kitabı ödünç alır
            libraryService.borrowBook("U-1", book1.getIsbn());

            // Bekleme sırası: U-2 -> U-3 -> U-4
            BorrowResult rWait1 = libraryService.borrowBook("U-2", book1.getIsbn());
            BorrowResult rWait2 = libraryService.borrowBook("U-3", book1.getIsbn());
            BorrowResult rWait3 = libraryService.borrowBook("U-4", book1.getIsbn());

            assertEquals(1, rWait1.getWaitlistPosition());
            assertEquals(2, rWait2.getWaitlistPosition());
            assertEquals(3, rWait3.getWaitlistPosition());
            assertEquals(List.of("U-2", "U-3", "U-4"),
                    libraryService.getWaitlist(book1.getIsbn()).stream().map(User::getId).toList());

            // İadelerde sırasıyla U-2, U-3 ve U-4 otomatik ödünç almalı
            ReturnResult ret1 = libraryService.returnBook("U-1", book1.getIsbn());
            assertNotNull(ret1.getAutoAssignedLoan());
            assertEquals("U-2", ret1.getAutoAssignedLoan().getUserId());

            ReturnResult ret2 = libraryService.returnBook("U-2", book1.getIsbn());
            assertNotNull(ret2.getAutoAssignedLoan());
            assertEquals("U-3", ret2.getAutoAssignedLoan().getUserId());

            ReturnResult ret3 = libraryService.returnBook("U-3", book1.getIsbn());
            assertNotNull(ret3.getAutoAssignedLoan());
            assertEquals("U-4", ret3.getAutoAssignedLoan().getUserId());

            ReturnResult ret4 = libraryService.returnBook("U-4", book1.getIsbn());
            assertNull(ret4.getAutoAssignedLoan());
            assertTrue(book1.isAvailable());
        }

        @Test
        @DisplayName("leaveWaitlist kullanıcıyı Book.waitList kuyruğundan temiz şekilde çıkarır")
        void leaveWaitlistRemovesUserCleanly() {
            libraryService.borrowBook("U-1", book1.getIsbn());
            libraryService.borrowBook("U-2", book1.getIsbn());
            libraryService.borrowBook("U-3", book1.getIsbn());

            assertTrue(libraryService.leaveWaitlist("U-2", book1.getIsbn()));
            assertFalse(libraryService.leaveWaitlist("U-2", book1.getIsbn()));
            assertEquals(List.of("U-3"),
                    libraryService.getWaitlist(book1.getIsbn()).stream().map(User::getId).toList());
        }

        @Test
        @DisplayName("Ödünç limitini sonradan dolduran bekleyen kullanıcı otomatik atamada atlanır")
        void waitlistSkipsUserWhoReachedBorrowLimitInMeantime() {
            libraryService.borrowBook("U-1", book1.getIsbn());
            libraryService.borrowBook("U-2", book1.getIsbn()); // 1. sırada
            libraryService.borrowBook("U-3", book1.getIsbn()); // 2. sırada

            // U-2 beklerken 3 farklı kitap alarak limitini doldurur
            libraryService.borrowBook("U-2", book2.getIsbn());
            libraryService.borrowBook("U-2", book3.getIsbn());
            libraryService.borrowBook("U-2", book4.getIsbn());

            // U-1 book1'i iade ettiğinde U-2 atlanıp kitap U-3'e atanmalı
            ReturnResult result = libraryService.returnBook("U-1", book1.getIsbn());
            assertNotNull(result.getAutoAssignedLoan());
            assertEquals("U-3", result.getAutoAssignedLoan().getUserId());
        }

        @Test
        @DisplayName("Gecikmeli iadede öğrenci (2.0 TL) ve akademisyen (1.0 TL) cezası doğru hesaplanır")
        void lateReturnCalculatesRoleSpecificFee() {
            libraryService.borrowBook("U-1", book1.getIsbn()); // Öğrenci: 14 gün
            libraryService.borrowBook("U-3", book2.getIsbn()); // Akademisyen: 30 gün

            testClock.advanceDays(19); // Öğrenci 5 gün gecikti
            ReturnResult studentReturn = libraryService.returnBook("U-1", book1.getIsbn());
            assertEquals(5, studentReturn.getLateDays());
            assertEquals(10.0, studentReturn.getLateFee(), 0.001);

            testClock.advanceDays(16); // Toplam 35. gün -> Akademisyen 5 gün gecikti
            ReturnResult academicReturn = libraryService.returnBook("U-3", book2.getIsbn());
            assertEquals(5, academicReturn.getLateDays());
            assertEquals(5.0, academicReturn.getLateFee(), 0.001);
        }

        @Test
        @DisplayName("Kullanıcıda aktif ödünç kaydı yoksa iade işlemi reddedilir")
        void returningUnborrowedBookThrowsBusinessRule() {
            assertThrows(BusinessRuleException.class,
                    () -> libraryService.returnBook("U-1", book1.getIsbn()));
        }
    }

    @Nested
    @DisplayName("3. Arama ve Sistem İstatistikleri")
    class SearchAndSummaryTests {

        @Test
        @DisplayName("Türkçe büyük/küçük harf duyarsız arama başlık, yazar ve ISBN eşleştirir")
        void searchBooksHandlesTurkishCharactersAndIsbn() {
            List<Book> turkishResult = libraryService.searchBooks("ileri");
            assertEquals(1, turkishResult.size());
            assertEquals(book2.getIsbn(), turkishResult.get(0).getIsbn());

            List<Book> authorResult = libraryService.searchBooks("ROBERT");
            assertEquals(1, authorResult.size());

            List<Book> isbnResult = libraryService.searchBooks("9780201633610");
            assertEquals(1, isbnResult.size());
        }

        @Test
        @DisplayName("getOverdueLoans ve getSummary sistem durumunu doğru raporlar")
        void overdueLoansAndSummaryReflectCurrentState() {
            libraryService.borrowBook("U-1", book1.getIsbn()); // 14 gün
            libraryService.borrowBook("U-2", book1.getIsbn()); // bekleme sırası
            reservationService.reserveDesk("U-1", "D-1", LocalDate.of(2026, 12, 5),
                    LocalTime.of(11, 0), LocalTime.of(13, 0));

            testClock.advanceDays(15);

            assertEquals(1, libraryService.getOverdueLoans().size());
            LibrarySummary summary = libraryService.getSummary();
            assertEquals(6, summary.getTotalBooks());
            assertEquals(5, summary.getAvailableBooks());
            assertEquals(3, summary.getTotalUsers());
            assertEquals(1, summary.getActiveLoanCount());
            assertEquals(1, summary.getOverdueLoanCount());
            assertEquals(1, summary.getTotalWaitlistEntries());
            assertEquals(3, summary.getTotalDesks());
            assertEquals(2, summary.getOccupiedDesks()); // D-1 rezerve + D-3 başlangıçtan dolu
            assertEquals(1, summary.getActiveReservationCount());
        }
    }

    @Nested
    @DisplayName("4. Çalışma Salonu Masa Rezervasyonu")
    class ReservationTests {

        private final LocalDate today = LocalDate.of(2026, 12, 5);

        @Test
        @DisplayName("Masa rezerve edilir ve bitişik çakışmayan saat aralığı kabul edilir")
        void reserveDeskAllowsAdjacentNonOverlappingSlots() {
            DeskReservation first = reservationService.reserveDesk(
                    "U-1", "D-1", today, LocalTime.of(10, 0), LocalTime.of(12, 0));
            DeskReservation adjacent = reservationService.reserveDesk(
                    "U-2", "D-1", today, LocalTime.of(12, 0), LocalTime.of(14, 0));

            assertTrue(first.isActive());
            assertTrue(adjacent.isActive());
            assertTrue(repository.findDeskById("D-1").orElseThrow().isOccupied());
            assertEquals(1, reservationService.getUserActiveReservations("U-1").size());
            assertEquals(2, reservationService.getDeskReservations("D-1", today).size());
        }

        @Test
        @DisplayName("Aynı masada çakışan saat aralığı DeskUnavailableException fırlatır")
        void overlappingDeskReservationThrowsUnavailable() {
            reservationService.reserveDesk(
                    "U-1", "D-1", today, LocalTime.of(10, 0), LocalTime.of(13, 0));

            assertThrows(DeskUnavailableException.class, () ->
                    reservationService.reserveDesk(
                            "U-2", "D-1", today, LocalTime.of(12, 0), LocalTime.of(14, 0)));
        }

        @Test
        @DisplayName("Aynı kullanıcı aynı saat aralığında iki farklı masayı rezerve edemez")
        void userCannotHoldOverlappingReservationsOnDifferentDesks() {
            reservationService.reserveDesk(
                    "U-1", "D-1", today, LocalTime.of(14, 0), LocalTime.of(16, 0));

            assertThrows(BusinessRuleException.class, () ->
                    reservationService.reserveDesk(
                            "U-1", "D-2", today, LocalTime.of(15, 0), LocalTime.of(17, 0)));
        }

        @Test
        @DisplayName("Öğrenci en fazla 4 saat, akademisyen en fazla 6 saat rezerve edebilir")
        void durationLimitDependsOnUserRole() {
            assertThrows(BusinessRuleException.class, () ->
                    reservationService.reserveDesk(
                            "U-1", "D-1", today, LocalTime.of(10, 0), LocalTime.of(15, 0)));

            DeskReservation academicRes = reservationService.reserveDesk(
                    "U-3", "D-1", today, LocalTime.of(10, 0), LocalTime.of(16, 0));
            assertTrue(academicRes.isActive());

            assertThrows(BusinessRuleException.class, () ->
                    reservationService.reserveDesk(
                            "U-3", "D-2", today, LocalTime.of(10, 0), LocalTime.of(17, 0)));
        }

        @Test
        @DisplayName("Başlangıçta dolu masa ve geçersiz zaman aralıkları reddedilir")
        void occupiedDeskAndInvalidWindowsAreRejected() {
            assertThrows(DeskUnavailableException.class, () ->
                    reservationService.reserveDesk(
                            "U-1", "D-3", today, LocalTime.of(10, 0), LocalTime.of(12, 0)));

            assertThrows(BusinessRuleException.class, () ->
                    reservationService.reserveDesk(
                            "U-1", "D-1", today.minusDays(1), LocalTime.of(10, 0), LocalTime.of(12, 0)));

            assertThrows(BusinessRuleException.class, () ->
                    reservationService.reserveDesk(
                            "U-1", "D-1", today, LocalTime.of(7, 30), LocalTime.of(9, 30)));

            assertThrows(BusinessRuleException.class, () ->
                    reservationService.reserveDesk(
                            "U-1", "D-1", today, LocalTime.of(10, 0), LocalTime.of(10, 15)));

            assertThrows(BusinessRuleException.class, () ->
                    reservationService.reserveDesk(
                            "U-1", "D-1", today, LocalTime.of(15, 0), LocalTime.of(14, 0)));
        }

        @Test
        @DisplayName("Rezervasyon iptali masayı serbest bırakır ve yetkisiz iptali engeller")
        void cancelReservationFreesSlotAndUpdatesDeskOccupiedFlag() {
            DeskReservation res = reservationService.reserveDesk(
                    "U-1", "D-1", today, LocalTime.of(10, 0), LocalTime.of(12, 0));

            assertThrows(BusinessRuleException.class,
                    () -> reservationService.cancelReservation(res.getReservationId(), "U-2"));

            reservationService.cancelReservation(res.getReservationId(), "U-1");
            assertTrue(reservationService.getUserActiveReservations("U-1").isEmpty());
            assertFalse(repository.findDeskById("D-1").orElseThrow().isOccupied());

            DeskReservation rebooked = reservationService.reserveDesk(
                    "U-2", "D-1", today, LocalTime.of(10, 0), LocalTime.of(12, 0));
            assertTrue(rebooked.isActive());
        }

        @Test
        @DisplayName("findAvailableDesks doluluk, kat ve priz filtrelerini doğru uygular")
        void findAvailableDesksFiltersByFloorAndPowerOutlet() {
            reservationService.reserveDesk(
                    "U-1", "D-1", today, LocalTime.of(10, 0), LocalTime.of(12, 0));

            // 10:00-12:00 arasında D-1 rezerve, D-3 dışarıdan dolu -> yalnızca D-2 müsait
            List<Desk> allAvailable = reservationService.findAvailableDesks(
                    today, LocalTime.of(10, 0), LocalTime.of(12, 0), null, null);
            assertEquals(List.of("D-2"), allAvailable.stream().map(Desk::getDeskId).toList());

            // Kat 1 filtresi veya priz filtresi boş dönmeli (D-2 kat 2 ve prizsiz)
            assertTrue(reservationService.findAvailableDesks(
                    today, LocalTime.of(10, 0), LocalTime.of(12, 0), 1, null).isEmpty());
            assertTrue(reservationService.findAvailableDesks(
                    today, LocalTime.of(10, 0), LocalTime.of(12, 0), null, true).isEmpty());

            // 14:00-16:00 arasında kat 1 + prizli olarak D-1 dönmeli
            List<Desk> afternoonFloor1 = reservationService.findAvailableDesks(
                    today, LocalTime.of(14, 0), LocalTime.of(16, 0), 1, true);
            assertEquals(List.of("D-1"), afternoonFloor1.stream().map(Desk::getDeskId).toList());
        }
    }

    @Nested
    @DisplayName("5. FileRepository CSV Veri Kalıcılığı (Round-Trip)")
    class PersistenceTests {

        @Test
        @DisplayName("FileRepository kullanıcı, virgüllü kitap, bekleme kuyruğu ve masaları CSV'den eksiksiz yükler")
        void fileRepositoryPersistsAndReloadsAllCoreEntities() throws IOException {
            Book commaBook = new Book("9780134092669", "Algorithms, Part II", "Robert Sedgewick");
            libraryService.registerBook(commaBook);

            // Ödünç al ve iki kullanıcıyı bekleme listesine ekle
            libraryService.borrowBook("U-1", commaBook.getIsbn());
            libraryService.borrowBook("U-2", commaBook.getIsbn());
            libraryService.borrowBook("U-3", commaBook.getIsbn());

            reservationService.reserveDesk("U-1", "D-1", LocalDate.of(2026, 12, 6),
                    LocalTime.of(9, 0), LocalTime.of(12, 0));

            FileRepository reloaded = new FileRepository(tempDir);
            reloaded.loadData();
            LibraryRepository reloadedRepo = reloaded.getRepository();

            Book loadedBook = reloadedRepo.findBookByIsbn("9780134092669").orElseThrow();
            assertEquals("Algorithms, Part II", loadedBook.getTitle());
            assertFalse(loadedBook.isAvailable());
            assertEquals(List.of("U-2", "U-3"),
                    loadedBook.getWaitList().stream().map(User::getId).toList());

            assertInstanceOf(Student.class, reloadedRepo.findUserById("U-1").orElseThrow());
            assertInstanceOf(Academic.class, reloadedRepo.findUserById("U-3").orElseThrow());
            assertTrue(reloadedRepo.findDeskById("D-1").orElseThrow().isOccupied());
            assertFalse(reloadedRepo.findDeskById("D-2").orElseThrow().isOccupied());
        }
    }

    /**
     * Testlerde gün ilerlemesini deterministik simüle eden Clock yardımcısı.
     */
    private static final class MutableTestClock extends Clock {

        private Instant currentInstant;
        private final ZoneId zone;

        private MutableTestClock(Instant initialInstant, ZoneId zone) {
            this.currentInstant = initialInstant;
            this.zone = zone;
        }

        void advanceDays(long days) {
            this.currentInstant = this.currentInstant.plus(days, ChronoUnit.DAYS);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableTestClock(currentInstant, zone);
        }

        @Override
        public Instant instant() {
            return currentInstant;
        }
    }
}
