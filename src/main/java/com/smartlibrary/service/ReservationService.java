package com.smartlibrary.service;

import com.smartlibrary.model.Academic;
import com.smartlibrary.model.Desk;
import com.smartlibrary.model.User;
import com.smartlibrary.repository.FileRepository;
import com.smartlibrary.repository.LibraryRepository;
import com.smartlibrary.service.exception.BusinessRuleException;
import com.smartlibrary.service.exception.DeskNotFoundException;
import com.smartlibrary.service.exception.DeskUnavailableException;
import com.smartlibrary.service.exception.LibraryException;
import com.smartlibrary.service.exception.UserNotFoundException;
import com.smartlibrary.util.InputValidator;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Çalışma masası kayıt, rezervasyon çakışma kontrolü ve filtreleme servisi.
 */
public class ReservationService implements ReservationOperations {

    public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    public static final LocalTime CLOSING_TIME = LocalTime.of(22, 0);
    public static final int MIN_DURATION_MINUTES = 30;
    public static final int STUDENT_MAX_HOURS = 4;
    public static final int ACADEMIC_MAX_HOURS = 6;

    private final LibraryRepository repository;
    private final FileRepository fileRepository;
    private final Clock clock;
    private final Map<String, DeskReservation> reservations = new HashMap<>();

    public ReservationService(LibraryRepository repository) {
        this(repository, null, Clock.systemDefaultZone());
    }

    public ReservationService(FileRepository fileRepository) {
        this(Objects.requireNonNull(fileRepository, "FileRepository boş olamaz.").getRepository(),
                fileRepository,
                Clock.systemDefaultZone());
    }

    public ReservationService(LibraryRepository repository, FileRepository fileRepository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "LibraryRepository boş olamaz.");
        this.fileRepository = fileRepository;
        this.clock = Objects.requireNonNull(clock, "Clock nesnesi boş olamaz.");
    }

    @Override
    public void registerDesk(Desk desk) {
        if (desk == null) {
            throw new BusinessRuleException("Masa nesnesi boş olamaz.");
        }
        if (InputValidator.isNullOrBlank(desk.getDeskId())) {
            throw new BusinessRuleException("Masa ID boş olamaz.");
        }
        if (desk.getFloor() < 0) {
            throw new BusinessRuleException("Kat numarası negatif olamaz.");
        }
        if (repository.containsDesk(desk.getDeskId())) {
            throw new BusinessRuleException("Bu ID ile kayıtlı bir çalışma masası zaten var: " + desk.getDeskId());
        }
        repository.addDesk(desk);
        persistIfConfigured();
    }

    @Override
    public DeskReservation reserveDesk(String userId, String deskId, LocalDate date,
                                       LocalTime startTime, LocalTime endTime) {
        validateDateAndTimeWindow(date, startTime, endTime);

        User user = findUserOrThrow(userId);
        Desk desk = findDeskOrThrow(deskId);

        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock);
        if (date.isBefore(today)) {
            throw new BusinessRuleException("Geçmiş bir tarih için masa rezervasyonu yapılamaz.");
        }
        if (date.equals(today) && !endTime.isAfter(now)) {
            throw new BusinessRuleException("Bitiş saati geçmiş bir zaman aralığı için rezervasyon yapılamaz.");
        }

        long durationMinutes = ChronoUnit.MINUTES.between(startTime, endTime);
        if (durationMinutes < MIN_DURATION_MINUTES) {
            throw new BusinessRuleException("Minimum rezervasyon süresi " + MIN_DURATION_MINUTES + " dakikadır.");
        }

        int maxHours = (user instanceof Academic) ? ACADEMIC_MAX_HOURS : STUDENT_MAX_HOURS;
        if (durationMinutes > maxHours * 60L) {
            String role = (user instanceof Academic) ? "Akademisyen" : "Öğrenci";
            throw new BusinessRuleException(
                    role + " tek seferde en fazla " + maxHours + " saat masa rezerve edebilir."
            );
        }

        if (desk.isOccupied() && !hasAnyActiveReservation(desk.getDeskId())) {
            throw new DeskUnavailableException(
                    "Seçilen çalışma masası şu anda dolu/kullanım dışı: " + desk.getDeskId()
            );
        }

        boolean deskBusy = reservations.values().stream()
                .anyMatch(res -> res.getDeskId().equals(desk.getDeskId()) && res.overlaps(date, startTime, endTime));
        if (deskBusy) {
            throw new DeskUnavailableException(
                    "Masa seçilen saat aralığında dolu: " + desk.getDeskId() + " (" + startTime + "-" + endTime + ")"
            );
        }

        boolean userBusy = reservations.values().stream()
                .anyMatch(res -> res.getUserId().equals(user.getId()) && res.overlaps(date, startTime, endTime));
        if (userBusy) {
            throw new BusinessRuleException(
                    "Aynı tarih ve saat aralığında zaten başka bir masa rezervasyonunuz var."
            );
        }

        String reservationId = "RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        DeskReservation reservation = new DeskReservation(
                reservationId,
                desk.getDeskId(),
                user.getId(),
                date,
                startTime,
                endTime
        );
        reservations.put(reservation.getReservationId(), reservation);
        desk.setOccupied(true);
        persistIfConfigured();

        return reservation;
    }

    @Override
    public void cancelReservation(String reservationId, String userId) {
        if (InputValidator.isNullOrBlank(reservationId)) {
            throw new BusinessRuleException("Rezervasyon ID boş olamaz.");
        }
        if (InputValidator.isNullOrBlank(userId)) {
            throw new BusinessRuleException("Üye ID boş olamaz.");
        }

        String normalizedResId = reservationId.trim();
        DeskReservation reservation = reservations.get(normalizedResId);
        if (reservation == null) {
            throw new BusinessRuleException("Rezervasyon bulunamadı: " + normalizedResId);
        }
        if (!reservation.isActive()) {
            throw new BusinessRuleException("Bu rezervasyon zaten iptal edilmiş.");
        }
        if (!reservation.getUserId().equals(userId.trim())) {
            throw new BusinessRuleException("Yalnızca kendi rezervasyonunuzu iptal edebilirsiniz.");
        }

        reservation.cancel();
        repository.findDeskById(reservation.getDeskId())
                .ifPresent(desk -> desk.setOccupied(hasAnyActiveReservation(desk.getDeskId())));
        persistIfConfigured();
    }

    @Override
    public List<Desk> findAvailableDesks(LocalDate date, LocalTime startTime, LocalTime endTime,
                                         Integer floorFilter, Boolean requiresPowerOutlet) {
        validateDateAndTimeWindow(date, startTime, endTime);

        return repository.getAllDesks().stream()
                .filter(desk -> !(desk.isOccupied() && !hasAnyActiveReservation(desk.getDeskId())))
                .filter(desk -> floorFilter == null || desk.getFloor() == floorFilter)
                .filter(desk -> requiresPowerOutlet == null || !requiresPowerOutlet || desk.hasPowerOutlet())
                .filter(desk -> reservations.values().stream()
                        .noneMatch(res -> res.getDeskId().equals(desk.getDeskId())
                                && res.overlaps(date, startTime, endTime)))
                .sorted(Comparator.comparing(Desk::getDeskId))
                .toList();
    }

    @Override
    public List<DeskReservation> getUserActiveReservations(String userId) {
        User user = findUserOrThrow(userId);
        return reservations.values().stream()
                .filter(res -> res.isActive() && res.getUserId().equals(user.getId()))
                .sorted(Comparator.comparing(DeskReservation::getDate)
                        .thenComparing(DeskReservation::getStartTime))
                .toList();
    }

    @Override
    public List<DeskReservation> getDeskReservations(String deskId, LocalDate date) {
        Desk desk = findDeskOrThrow(deskId);
        if (date == null) {
            throw new BusinessRuleException("Tarih boş olamaz.");
        }
        return reservations.values().stream()
                .filter(res -> res.isActive()
                        && res.getDeskId().equals(desk.getDeskId())
                        && res.getDate().equals(date))
                .sorted(Comparator.comparing(DeskReservation::getStartTime))
                .toList();
    }

    @Override
    public List<DeskReservation> getAllActiveReservations() {
        return reservations.values().stream()
                .filter(DeskReservation::isActive)
                .sorted(Comparator.comparing(DeskReservation::getDate)
                        .thenComparing(DeskReservation::getStartTime)
                        .thenComparing(DeskReservation::getDeskId))
                .toList();
    }

    private boolean hasAnyActiveReservation(String deskId) {
        return reservations.values().stream()
                .anyMatch(res -> res.isActive() && res.getDeskId().equals(deskId));
    }

    private void validateDateAndTimeWindow(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (date == null || startTime == null || endTime == null) {
            throw new BusinessRuleException("Tarih, başlangıç saati ve bitiş saati boş olamaz.");
        }
        if (!startTime.isBefore(endTime)) {
            throw new BusinessRuleException("Başlangıç saati bitiş saatinden önce olmalıdır.");
        }
        if (startTime.isBefore(OPENING_TIME) || endTime.isAfter(CLOSING_TIME)) {
            throw new BusinessRuleException(
                    "Çalışma salonu rezervasyonları " + OPENING_TIME + " - " + CLOSING_TIME
                            + " saatleri arasında yapılabilir."
            );
        }
    }

    private User findUserOrThrow(String userId) {
        if (InputValidator.isNullOrBlank(userId)) {
            throw new BusinessRuleException("Üye ID boş olamaz.");
        }
        String normalized = userId.trim();
        return repository.findUserById(normalized)
                .orElseThrow(() -> new UserNotFoundException(normalized));
    }

    private Desk findDeskOrThrow(String deskId) {
        if (InputValidator.isNullOrBlank(deskId)) {
            throw new BusinessRuleException("Masa ID boş olamaz.");
        }
        String normalized = deskId.trim();
        return repository.findDeskById(normalized)
                .orElseThrow(() -> new DeskNotFoundException(normalized));
    }

    private void persistIfConfigured() {
        if (fileRepository != null) {
            try {
                fileRepository.saveData(repository);
            } catch (IOException e) {
                throw new LibraryException("Masa verileri CSV dosyasına kaydedilemedi: " + e.getMessage(), e);
            }
        }
    }
}
