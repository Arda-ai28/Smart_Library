# SmartLibrary — Akıllı Kütüphane ve Çalışma Salonu Yönetim Sistemi

**SmartLibrary**, üniversite kütüphaneleri için kitap ödünç alma/iade, bekleme sırası yönetimi ve çalışma masası rezervasyonu süreçlerini tek bir çatı altında toplayan, **Java 21** ve **Maven** tabanlı konsol otomasyon uygulamasıdır.

---

## Temel Özellikler

- **Kitap ve Üye Yönetimi:** 13 haneli ISBN ve kurumsal e-posta (`@klu.edu.tr`) doğrulamasıyla kitap ve üye kaydı, Türkçe karakter ve büyük/küçük harf duyarsız arama.
- **Rol Bazlı Ödünç Kuralları:**
  - **Öğrenci (`Student`):** Aynı anda en fazla **3 kitap**, **14 gün** ödünç süresi, gecikmede **2.00 TL/gün** ceza.
  - **Akademisyen (`Academic`):** Aynı anda en fazla **5 kitap**, **30 gün** ödünç süresi, gecikmede **1.00 TL/gün** ceza.
- **Otomatik Bekleme Sırası (FIFO Kuyruk):** Ödünçte olan bir kitap talep edildiğinde kullanıcı kitabın bekleme sırasına (`Queue<User>`) eklenir. Kitap iade edildiğinde sıradaki ilk uygun üyeye otomatik olarak ödünç atanır.
- **Çalışma Salonu Masa Rezervasyonu:** `08:00`–`22:00` çalışma saatleri içinde minimum **30 dakika**, öğrenciler için en fazla **4 saat**, akademisyenler için en fazla **6 saat** rezervasyon; aynı masa veya aynı kullanıcı için zaman çakışması engeli, kat ve priz filtresiyle müsait masa arama ve rezervasyon iptali.
- **CSV Veri Kalıcılığı:** Tüm üye, kitap (bekleme listesi dahil) ve çalışma masası kayıtları `data/` dizini altında UTF-8 formatında (`users.csv`, `books.csv`, `desks.csv`) saklanır ve uygulama açılışında bellekteki `HashMap` önbelleğine yüklenir.
- **Kapsamlı Test Paketi:** Ödünç alma, limit kontrolü, bekleme kuyruğu, gecikme cezası, masa rezervasyonu çakışmaları ve CSV kalıcılığını kapsayan **22 adet JUnit 5** birim ve entegrasyon testi.

---

## Proje Mimarisi

```text
src/
├── main/java/com/smartlibrary/
│   ├── Main.java                      # Uygulama giriş noktası
│   ├── model/                         # User (abstract), Student, Academic, Book, Desk
│   ├── repository/                    # LibraryRepository (HashMap), FileRepository (CSV)
│   ├── util/                          # InputValidator (ISBN ve e-posta doğrulama)
│   ├── service/                       # LibraryService, ReservationService, arayüzler ve kayıt modelleri
│   │   └── exception/                 # Özel iş kuralı ve bulunamadı istisnaları
│   └── ui/                            # ConsoleUi (11 seçenekli menü), SampleDataSeeder
└── test/java/com/smartlibrary/service/
    └── LibraryTest.java               # JUnit 5 test paketi (22 test)
```

---

## Gereksinimler ve Kurulum

- **Java Development Kit (JDK):** 21 veya üzeri
- **Apache Maven:** 3.9+ (veya IntelliJ IDEA dahili Maven)

### Projeyi Klonlama

```bash
git clone https://github.com/uzeyircavusoglu43-create/Smart_library.git
cd Smart_library
```

### IntelliJ IDEA ile Çalıştırma

1. **File > Open** ile proje klasöründeki `pom.xml` dosyasını açın ve Maven bağımlılıklarını senkronize edin (**Reload All Maven Projects**).
2. Proje SDK'sının **Java 21+** olduğundan emin olun.
3. Uygulamayı başlatmak için `com.smartlibrary.Main` sınıfını çalıştırın.
   - İlk çalıştırmada `data/` klasörü boşsa `SampleDataSeeder` örnek kitap, üye ve çalışma masalarını otomatik olarak oluşturur.
4. Testleri çalıştırmak için `src/test/java/com/smartlibrary/service/LibraryTest.java` dosyasını **Run 'LibraryTest'** ile başlatın.

### Komut Satırından Çalıştırma

```bash
# Birim ve entegrasyon testlerini çalıştır
mvn test

# Projeyi derle ve uygulamayı başlat
mvn compile
java -cp target/classes com.smartlibrary.Main
```

---

## Katkıda Bulunanlar ve Görev Dağılımı

| Katman | Geliştirici | Git Branch | Sorumluluk Alanı |
| :--- | :--- | :--- | :--- |
| **Çekirdek Veri ve Depolama** | [@Arda-ai28](https://github.com/Arda-ai28) | `feature/core-data-layer` | `model`, `repository`, `util` (`Book`, `User`, `Student`, `Academic`, `Desk`, `LibraryRepository`, `FileRepository`, `InputValidator`) |
| **İş Mantığı, Arayüz ve Test** | [@uzeyircavusoglu43-create](https://github.com/uzeyircavusoglu43-create) | `feature/business-logic-ui` | `service`, `ui`, `test`, `Main` (`LibraryService`, `ReservationService`, `ConsoleUi`, `SampleDataSeeder`, `LibraryTest`) |
