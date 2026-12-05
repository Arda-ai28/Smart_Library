# SmartLibrary — Akıllı Kütüphane ve Çalışma Salonu Yönetim Sistemi

Yazılım / Bilgisayar Mühendisliği 2. sınıf düzeyinde **Nesne Yönelimli Programlama (OOP)** ve **Veri Yapıları** prensiplerini bir araya getiren, **Java 21 / Maven / JUnit 5** tabanlı konsol otomasyon sistemidir.

---

## Ekip ve Dal (Branch) Dağılımı

GitHub üzerinde çakışma (*merge conflict*) yaşamadan paralel geliştirme yapılabilmesi için proje iki katmana ayrılmıştır:

| Modül / Katman | 1. Kişi — Çekirdek Veri ve Depolama Mimarı | 2. Kişi — İş Mantığı ve Uygulama Geliştirici |
| :--- | :--- | :--- |
| **Geliştirici** | [@Arda-ai28](https://github.com/Arda-ai28) | [@uzeyircavusoglu43-create](https://github.com/uzeyircavusoglu43-create) |
| **Git Branch** | `feature/core-data-layer` | `feature/business-logic-ui` |
| **Paketler** | `com.smartlibrary.model`, `repository`, `util` | `com.smartlibrary.service`, `service.exception`, `ui`, `test`, `Main` |
| **Başlıca Sınıflar** | `User`, `Student`, `Academic`, `Book`, `Desk`, `LibraryRepository`, `FileRepository`, `InputValidator` | `LibraryOperations`, `ReservationOperations`, `LibraryService`, `ReservationService`, `LoanRecord`, `DeskReservation`, `ConsoleUi`, `SampleDataSeeder`, `Main`, `LibraryTest` |

---

## Kullanılan OOP ve Veri Yapıları Prensipleri

- **Kalıtım ve Polimorfizm (`Inheritance`):** Soyut `User` sınıfından türeyen `Student` (en fazla **3** kitap, 14 gün, `2.0 TL/gün` gecikme cezası) ve `Academic` (en fazla **5** kitap, 30 gün, `1.0 TL/gün` gecikme cezası) alt sınıfları.
- **Arayüzler (`Interfaces`):** İş mantığı sınırlarını tanımlayan `LibraryOperations` ve `ReservationOperations` arayüzleri.
- **`HashMap` Önbellekleme ve Arama:** `LibraryRepository` içinde kitap (`ISBN`), üye (`ID`) ve masa (`deskId`) kayıtlarına $O(1)$ erişim; servis katmanında ödünç ve rezervasyon kayıtlarının yönetimi.
- **`Queue<User>` Bekleme Sırası (FIFO):** Kitap ödünçte olduğunda `Book#addToWaitList(User)` ile kullanıcılar bekleme kuyruğuna eklenir; iade edildiğinde `Book#pollWaitList()` üzerinden sıradaki ilk uygun kullanıcıya otomatik atanır.
- **Çalışma Salonu Masa Rezervasyonu:** `08:00`–`22:00` saatleri arasında minimum 30 dk, rol bazlı maksimum süre (`Öğrenci 4 saat`, `Akademisyen 6 saat`), zaman aralığı çakışma kontrolü, kat ve priz filtresi.
- **CSV Veri Kalıcılığı (`FileRepository`):** `data/` klasörü altında UTF-8 formatında `users.csv`, `books.csv` (bekleme listesi dahil) ve `desks.csv` kalıcılığı.
- **Girdi Doğrulama (`InputValidator`):** 13 haneli ISBN ve `@klu.edu.tr` kurumsal e-posta doğrulaması.
- **Birim ve Entegrasyon Testleri (`JUnit 5`):** `LibraryTest` sınıfında 5 test grubu altında **22** JUnit 5 testi.

---

## IntelliJ IDEA ve Maven ile Çalıştırma

1. IntelliJ IDEA'da **File > Open** ile `pom.xml` dosyasını açın ve **Reload All Maven Projects** ile bağımlılıkları senkronize edin.
2. Proje SDK'sını **Java 21** (veya üzeri) olarak seçin.
3. Uygulamayı başlatmak için `src/main/java/com/smartlibrary/Main.java` dosyasını çalıştırın.
4. Testleri çalıştırmak için `src/test/java/com/smartlibrary/service/LibraryTest.java` üzerinde **Run 'LibraryTest'** seçin veya terminalden çalıştırın:

```powershell
mvn test
```

---

## GitHub Pull Request (PR) Birleştirme Sırası

1. Repo sahibi **Settings > Collaborators** üzerinden ekip arkadaşını (`Arda-ai28`) projeye ekler.
2. **PR #1:** `feature/core-data-layer` $\rightarrow$ `main` birleştirilir.
3. **PR #2:** `feature/business-logic-ui` $\rightarrow$ `main` birleştirilir (aynı dosyalara dokunulmadığı için çakışmasız birleşir).
