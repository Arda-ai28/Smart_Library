package com.smartlibrary.service;

import com.smartlibrary.model.Desk;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Çalışma masası kayıt, rezervasyon ve müsaitlik filtreleme iş kuralları arayüzü.
 */
public interface ReservationOperations {

    void registerDesk(Desk desk);

    DeskReservation reserveDesk(String userId, String deskId, LocalDate date,
                                LocalTime startTime, LocalTime endTime);

    void cancelReservation(String reservationId, String userId);

    List<Desk> findAvailableDesks(LocalDate date, LocalTime startTime, LocalTime endTime,
                                  Integer floorFilter, Boolean requiresPowerOutlet);

    List<DeskReservation> getUserActiveReservations(String userId);

    List<DeskReservation> getDeskReservations(String deskId, LocalDate date);

    List<DeskReservation> getAllActiveReservations();
}
