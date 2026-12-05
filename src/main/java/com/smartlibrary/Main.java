package com.smartlibrary;

import com.smartlibrary.repository.FileRepository;
import com.smartlibrary.service.LibraryService;
import com.smartlibrary.service.ReservationService;
import com.smartlibrary.ui.ConsoleUi;
import com.smartlibrary.ui.SampleDataSeeder;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;

/**
 * SmartLibrary uygulama giriş noktası.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        PrintStream utf8Out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        FileRepository fileRepository = new FileRepository(Path.of("data"));
        try {
            fileRepository.loadData();
            SampleDataSeeder.seedIfEmpty(fileRepository);
        } catch (IOException e) {
            utf8Out.println("[HATA] Veriler yüklenirken hata oluştu: " + e.getMessage());
            return;
        }

        LibraryService libraryService = new LibraryService(fileRepository);
        ReservationService reservationService = new ReservationService(fileRepository);
        libraryService.attachReservationOperations(reservationService);

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        ConsoleUi ui = new ConsoleUi(
                fileRepository.getRepository(),
                libraryService,
                reservationService,
                scanner,
                utf8Out
        );
        ui.start();
    }
}
