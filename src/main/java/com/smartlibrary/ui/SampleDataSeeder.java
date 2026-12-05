package com.smartlibrary.ui;

import com.smartlibrary.model.Academic;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.Desk;
import com.smartlibrary.model.Student;
import com.smartlibrary.repository.FileRepository;
import com.smartlibrary.repository.LibraryRepository;

import java.io.IOException;

/**
 * Uygulama ilk kez boş bir veri klasörüyle çalıştırıldığında örnek kitap,
 * {@code @klu.edu.tr} uzantılı üye ve çalışma masası kayıtlarını yükler.
 */
public final class SampleDataSeeder {

    private SampleDataSeeder() {
    }

    public static void seedIfEmpty(FileRepository fileRepository) throws IOException {
        LibraryRepository repository = fileRepository.getRepository();
        if (!repository.getAllBooks().isEmpty()
                || !repository.getAllUsers().isEmpty()
                || !repository.getAllDesks().isEmpty()) {
            return;
        }

        // 13 haneli geçerli ISBN'lere sahip örnek kitaplar
        repository.addBook(new Book("9780134685991", "Effective Java", "Joshua Bloch"));
        repository.addBook(new Book("9780132350884", "Clean Code", "Robert C. Martin"));
        repository.addBook(new Book("9780262046305", "Introduction to Algorithms", "Thomas H. Cormen"));
        repository.addBook(new Book("9780201633610", "Design Patterns", "Erich Gamma"));
        repository.addBook(new Book("9780134494166", "Clean Architecture", "Robert C. Martin"));
        repository.addBook(new Book("9781492040347", "Designing Data-Intensive Applications", "Martin Kleppmann"));

        // @klu.edu.tr kurumsal e-posta uzantılı örnek üyeler
        repository.addUser(new Student("U-101", "Ahmet Yılmaz", "ahmet.yilmaz@klu.edu.tr"));
        repository.addUser(new Student("U-102", "Zeynep Demir", "zeynep.demir@klu.edu.tr"));
        repository.addUser(new Academic("U-201", "Dr. Ayşe Kaya", "ayse.kaya@klu.edu.tr"));
        repository.addUser(new Academic("U-202", "Prof. Dr. Mehmet Öz", "mehmet.oz@klu.edu.tr"));

        // Kat ve priz çeşitliliğine sahip çalışma masaları (D-302 başlangıçta dolu)
        repository.addDesk(new Desk("D-101", 1, true));
        repository.addDesk(new Desk("D-102", 1, false));
        repository.addDesk(new Desk("D-201", 2, true));
        repository.addDesk(new Desk("D-202", 2, false));
        repository.addDesk(new Desk("D-301", 3, true));
        repository.addDesk(new Desk("D-302", 3, false, true));

        fileRepository.saveData();
    }
}
