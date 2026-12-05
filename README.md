# SmartLibrary

**SmartLibrary**, kitap ödünç alma/iade süreçlerini, otomatik bekleme sırasını ve çalışma masası rezervasyonlarını yöneten **Java 21** ve **Maven** tabanlı konsol uygulamasıdır.

---

## Özellikler

- **Kitap ve Üye Yönetimi:** 13 haneli ISBN ve e-posta format doğrulaması ile kayıt yönetimi; başlık, yazar ve ISBN üzerinden Türkçe karakter destekli arama.
- **Rol Bazlı Ödünç Kuralları:**
  - `Student`: En fazla 3 aktif kitap, 14 gün süre, günlük 2.00 TL gecikme ücreti.
  - `Academic`: En fazla 5 aktif kitap, 30 gün süre, günlük 1.00 TL gecikme ücreti.
- **FIFO Bekleme Sırası:** Ödünçte olan kitaplar için kullanıcılar bekleme kuyruğuna (`Queue<User>`) alınır; kitap iade edildiğinde sıradaki ilk uygun kullanıcıya otomatik olarak atanır.
- **Çalışma Masası Rezervasyonu:** `08:00`–`22:00` saatleri arasında minimum 30 dakikalık, role göre maksimum 4 veya 6 saatlik rezervasyon; masa ve kullanıcı bazlı zaman çakışması engeli, kat ve priz filtresi ile müsait masa sorgulama ve iptal işlemleri.
- **CSV Kalıcılığı:** Üye, kitap (bekleme sırası dahil) ve masa kayıtları `data/` dizini altında UTF-8 CSV dosyalarına (`users.csv`, `books.csv`, `desks.csv`) kaydedilir ve başlangıçta `HashMap` önbelleğine yüklenir.
- **Otomatik Testler:** Ödünç alma, limit kuralları, bekleme sırası, gecikme hesabı, rezervasyon çakışmaları ve CSV kalıcılığını doğrulayan 22 JUnit 5 testi.

---

## Teknoloji Yığını

- **Dil:** Java 21
- **Derleme ve Bağımlılık Yönetimi:** Apache Maven
- **Test:** JUnit 5 (`junit-jupiter`)
- **Depolama:** Bellek içi `HashMap` önbelleği + UTF-8 CSV dosya kalıcılığı

---

## Proje Yapısı

```text
src/
├── main/java/com/smartlibrary/
│   ├── Main.java                      # Uygulama giriş noktası
│   ├── model/                         # User, Student, Academic, Book, Desk
│   ├── repository/                    # LibraryRepository, FileRepository
│   ├── util/                          # InputValidator
│   ├── service/                       # LibraryService, ReservationService, arayüzler ve kayıt modelleri
│   │   └── exception/                 # Özel alan istisnaları
│   └── ui/                            # ConsoleUi, SampleDataSeeder
└── test/java/com/smartlibrary/service/
    └── LibraryTest.java               # JUnit 5 birim ve entegrasyon testleri
```

---

## Kurulum ve Çalıştırma

### Gereksinimler
- JDK 21+
- Apache Maven 3.9+ (veya IntelliJ IDEA dahili Maven)

### Klonlama ve Çalıştırma

```bash
git clone https://github.com/uzeyircavusoglu43-create/Smart_library.git
cd Smart_library
```

```bash
# Testleri çalıştır
mvn test

# Derle ve uygulamayı başlat
mvn compile
java -cp target/classes com.smartlibrary.Main
```

IntelliJ IDEA kullanıyorsanız `pom.xml` dosyasını açıp Maven projesini senkronize ettikten sonra `com.smartlibrary.Main` sınıfını doğrudan çalıştırabilirsiniz. İlk çalıştırmada `data/` dizini boşsa başlangıç verileri otomatik olarak oluşturulur.

---

## Katkıda Bulunanlar

| Geliştirici | Branch | Kapsam |
| :--- | :--- | :--- |
| [@Arda-ai28](https://github.com/Arda-ai28) | `feature/core-data-layer` | `model`, `repository`, `util` |
| [@uzeyircavusoglu43-create](https://github.com/uzeyircavusoglu43-create) | `feature/business-logic-ui` | `service`, `ui`, `test`, `Main` |
