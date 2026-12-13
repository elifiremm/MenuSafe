# MenuSafe — Akıllı Menü ve Alerjen Kontrol Sistemi

MenuSafe, restoran menüsünü yemek adı, içerik, kategori, beslenme tercihi ve alerjen bilgilerine göre filtreleyen bir Spring Boot uygulamasıdır. Proje, yazılım test otomasyonu dersi kapsamında aynı iş kuralının birim, REST API ve tarayıcı düzeyinde nasıl sınandığını ve yerel bir dil modelinin test raporlarını nasıl yorumladığını incelemek için geliştirilmiştir.

**Belgelenen test çalıştırması:** [70 testin tamamı başarılı](docs/test-evidence/analysis.md) · Satır kapsamı **%75,38** · Dal kapsamı **%90** · Metot kapsamı **%92,59**

> **Alerjen uyarısı** — Örnek veriler gerçek restoran alerjen beyanı değildir. Menü ve görseller alerjen güvenliğini garanti etmez.

## Özellikler

**Menü (`/`)**

- Yemek adında ve malzemelerde arama, kategori ve beslenme türüyle birlikte filtreleme.
- 14 alerjen arasından bir veya birden fazla seçim, sonuç sayacı ve filtreleri sıfırlama.
- Mobil ve masaüstü ekranlarda fotoğraflı yemek kartları, Türk lirası cinsinden fiyat ve ayrıntı penceresi.

**Yönetim paneli (`/admin`)**

- Yemekleri listeleme, ekleme, düzenleme ve onayla silme.
- İçerik, fiyat, kategori, görsel, beslenme türü ve alerjen bilgilerinin yönetimi.
- Form doğrulama, Türkçe hata mesajları ve işlem bildirimleri.

**Filtreleme kuralları**

Vejetaryen seçiminde vegan yemekler de listelenir. Vegan seçiminde yalnız vegan yemekler görünür. Birden fazla alerjen seçildiğinde bunlardan herhangi birini içeren yemek elenir.

| Alerjen kaydı | Süt hariç tutulduğunda |
|---|---|
| `allergensKnown=true`, `allergens=["MILK"]` | Listelenmez |
| `allergensKnown=true`, `allergens=[]` | Diğer koşulları sağlıyorsa listelenir |
| `allergensKnown=false`, liste boş veya kısmi | Listelenmez |

## Kurulum ve çalıştırma

JDK 21 ve Git gereklidir. Maven Wrapper projeye dahildir. İlk çalıştırmada Maven ve bağımlılıkları için internet erişimi gerekir. Ollama yalnızca isteğe bağlı test analizi için kullanılır.

```sh
git clone https://github.com/elifiremm/MenuSafe.git
cd MenuSafe
./mvnw -v
./mvnw spring-boot:run
```

`./mvnw -v` çıktısında Java sürümünün 21 olduğunu kontrol edin. macOS'ta gerekirse `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` komutuyla JDK'yı seçin. Windows'ta `./mvnw` yerine `.\mvnw.cmd` kullanın.

| Yerel adres | İçerik |
|---|---|
| [Ana menü](http://localhost:8080/) | Yemekler ve filtreler |
| [Yönetim paneli](http://localhost:8080/admin) | Geliştirme ve test amaçlı kayıt yönetimi |
| [REST API](http://localhost:8080/api/meals) | JSON biçiminde menü |

Geliştirme verileri `./data/menusafe.mv.db` dosyasında tutulur. Uygulama başlarken yemek tablosu boşsa 20 örnek kayıt eklenir. Tüm yemekler silinirse sonraki başlatmada örnekler yeniden yüklenir. Testlerde ayrı, bellek içi H2 veritabanları kullanılır.

## Teknolojiler ve mimari

| Katman | Teknolojiler |
|---|---|
| Uygulama | Java 21, Spring Boot 4.2.0, Spring MVC, Jakarta Validation |
| Veri erişimi | Spring Data JPA, Hibernate, H2 |
| Arayüz | Thymeleaf, HTML5, CSS3, Vanilla JavaScript, Fetch API |
| Test | JUnit Jupiter 5 ve 6, Mockito, MockMvc, Selenium WebDriver, Selenium Manager |
| Derleme ve ölçüm | Maven Wrapper, Surefire, Failsafe, JaCoCo |
| Test analizi | Java HttpClient, Jackson, Ollama, `qwen2.5-coder:3b` |

Spring MVC sayfaları Thymeleaf ile sunar. Tarayıcı, menü ve yönetim işlemleri için aynı REST API'yi kullanır. `MealController` istekleri `MealService` sınıfına iletir. `MealSpecifications` filtre koşullarını birleştirir ve `MealRepository` sorguları H2 üzerinde çalıştırır. `ApiExceptionHandler` hata yanıtlarını merkezî olarak biçimlendirir.

```text
src/
├── main/
│   ├── java/com/menusafe/menusafe/
│   │   ├── config/                 Örnek menü verileri
│   │   ├── controller/             MVC sayfaları ve REST API
│   │   ├── dto/                    İstek, filtre ve yanıt nesneleri
│   │   ├── exception/              Hata yönetimi
│   │   ├── model/                  Meal ve enum türleri
│   │   ├── repository/             JPA ve dinamik sorgular
│   │   └── service/                İş mantığı
│   └── resources/
│       ├── templates/              Thymeleaf şablonları
│       └── static/                 CSS, JavaScript ve yerel görseller
└── test/
    ├── java/com/menusafe/menusafe/
    │   ├── agent/                  Analiz ajanı ve birim testleri
    │   ├── dto/ ve service/        Uygulama birim testleri
    │   ├── integration/            REST API entegrasyon testleri
    │   └── e2e/                    Selenium testleri ve sayfa nesneleri
    └── resources/                  İzole test yapılandırması
docs/test-evidence/                 Saklanan test ve analiz raporları
```

## REST API

| Yöntem | Yol | İşlem | Başarılı yanıt |
|---|---|---|---|
| GET | `/api/meals` | Listele, ara ve filtrele | 200 |
| GET | `/api/meals/{id}` | Yemek ayrıntısını getir | 200 |
| POST | `/api/meals` | Yeni yemek oluştur | 201 |
| PUT | `/api/meals/{id}` | Mevcut yemeği güncelle | 200 |
| DELETE | `/api/meals/{id}` | Yemeği sil | 204 |

Listeleme parametreleri isteğe bağlıdır. Geçersiz istekler için `400`, bulunamayan yemek için `404` döner. Aramada eşleşme yoksa yanıt `200` ve boş bir JSON dizisidir.

| Parametre | Değerler veya örnek |
|---|---|
| `search` | Ad veya içerikte aranacak metin, örneğin `limon` |
| `category` | `STARTER`, `MAIN_COURSE`, `SALAD`, `DESSERT`, `BEVERAGE` |
| `dietType` | `NORMAL`, `VEGETARIAN`, `VEGAN` |
| `excludeAllergens` | [Alerjen kodları](src/main/java/com/menusafe/menusafe/model/Allergen.java) virgülle ayrılabilir veya parametre tekrarlanabilir. |

Örneğin limon içeren vejetaryen salataları süt ve susamı hariç tutarak aramak için:

```sh
curl 'http://localhost:8080/api/meals?search=limon&category=SALAD&dietType=VEGETARIAN&excludeAllergens=MILK,SESAME'
```

## Test otomasyonu ve kanıtlar

13 Aralık 2026 tarihli yerel çalıştırmada **70 test başarılı oldu**. Başarısız, hatalı veya atlanmış test yoktu. Sayılar [arşivlenen rapora](docs/test-evidence/analysis.md) aittir ve canlı CI durumu göstermez.

| Test grubu | Adet | Doğrulanan davranış |
|---|---:|---|
| Uygulama birim testleri | 20 | Servis işlemleri, DTO dönüşümleri, doğrulama ve sınır değerleri |
| AI Agent birim testleri | 10 | XML ayrıştırma, sayaçlar, güvenilmeyen girdi ve bağlantı hataları |
| Spring Context Test | 1 | Uygulama bağlamının yüklenmesi |
| Integration Test | 25 | MockMvc, REST API, JPA ve H2 üzerinden filtreler ve hata yanıtları |
| Selenium E2E Test | 14 | Chrome üzerinden menü ve yönetim paneli akışları |
| **Toplam** | **70** | **70 başarılı** |

JUnit 5 birim testlerini, JUnit 6 ise Spring bağlamı, entegrasyon ve E2E testlerini çalıştırır. Selenium Manager, Chrome ve ChromeDriver'ı yönetir. İlk indirme için ağ erişimi gerekebilir. E2E testleri uygulamayı rastgele portta başlatır ve her testten sonra tarayıcıyı ve test verilerini temizler.

```sh
# Birim ve Spring Context testleri
./mvnw clean test

# Tüm testler ve birleşik JaCoCo raporu
./mvnw clean verify -Dheadless=true

# Yalnız Selenium testleri, görünür Chrome penceresiyle
./mvnw test-compile failsafe:integration-test failsafe:verify -Dit.test=MenuSafeE2EIT -Dheadless=false
```

### JaCoCo sonuçları

| Ölçüt | Kapsanan / toplam | Oran |
|---|---:|---:|
| Satır (Line Coverage) | 98 / 130 | %75,38 |
| Dal (Branch Coverage) | 18 / 20 | %90 |
| Metot (Method Coverage) | 50 / 54 | %92,59 |

JaCoCo uygulamanın Java kodunu ölçer. Tarayıcıdaki JavaScript ve test kaynaklarındaki analiz ajanı bu oranlara dahil değildir. `verify` sonrasında rapor `target/site/jacoco/index.html` konumundadır. Test çıktıları `target/surefire-reports/` ve `target/failsafe-reports/` altında, hata ekran görüntüleri varsa `target/screenshots/` altında bulunur.

## Yerel yapay zekâ ile test analizi

Ajan, Surefire ve Failsafe XML dosyalarını okuyup test sayılarını ve JaCoCo oranlarını Java ile hesaplar. Ollama üzerinden çalışan `qwen2.5-coder:3b` modeli hata izlerini yorumlar ve yeni test örnekleri önerir. Model çıktıları doğrulanmış sonuçlardan ayrı gösterilir. Ajan önerilen kodu otomatik olarak çalıştırmaz veya kaynak dosyalarına yazmaz.

Ollama kurulu olmalıdır. Sunucu çalışmıyorsa ayrı bir terminalde `ollama serve` başlatın. Modeli ilk kullanımda indirin.

```sh
ollama pull qwen2.5-coder:3b
./mvnw clean verify -Dheadless=true
./mvnw test-compile exec:java@analyze
```

Testler başarısız olursa da son komutu ayrıca çalıştırabilirsiniz. Arada `clean` çalıştırmak hata kanıtlarını siler. Ajanın çıkış kodu analiz işlemini, Maven test komutunun çıkış kodu test sonucunu ifade eder.

Varsayılan adres `http://localhost:11434`, çıktı dosyası `target/ai-reports/analysis.md` şeklindedir. Normal testlerde Ollama bağlantısı taklit edilir. API anahtarı gerekmez. Model, adres ve zaman aşımı seçenekleri için [ajan kullanım kılavuzuna](AI-ANALYSIS.md) bakın.

### Arşivlenen analizler

- [Başarılı çalıştırmanın analizi](docs/test-evidence/analysis.md) — Test grupları, kapsam oranları ve model önerileri. Modelin tekrarlanan alerjenlerle geçersiz beslenme türü arasında kurduğu ilişki testlerle doğrulanmamıştır.
- [Kasıtlı başarısızlık analizi](docs/test-evidence/failure-analysis.md) — Geçici bir test, `allergensKnown=false` değeri için yanlışlıkla `true` bekleyecek şekilde tasarlandı. Model sınıfı, metodu ve değer uyuşmazlığını belirledi.
- [Orijinal Surefire hata çıktısı](docs/test-evidence/failure-surefire.txt) — İzole deneyde Maven çıkış kodu `1` oldu. Geçici test sonrasında kaldırıldı ve 70 testlik toplama dahil edilmedi.

## GitHub Actions ile sürekli entegrasyon

[MenuSafe CI](.github/workflows/ci.yml) her dala yapılan push işleminde, `main` hedefli pull request açıldığında, yeniden açıldığında veya yeni commit ile güncellendiğinde çalışır. Manuel çalıştırmak için workflow varsayılan dala eklendikten sonra [Actions → MenuSafe CI](https://github.com/elifiremm/MenuSafe/actions/workflows/ci.yml) sayfasından **Run workflow** seçilir.

### Doğrulama akışı

1. `verify` işi GitHub tarafından sağlanan Ubuntu 24.04 ortamında Temurin JDK 21 kurar, Maven bağımlılıklarını önbelleğe alır ve Chrome ile ChromeDriver sürümlerini kontrol eder. Depo izni `contents: read` ile sınırlıdır.
2. `./mvnw -B clean verify -Dheadless=true` komutu birim, Spring Context, entegrasyon ve Selenium testlerini çalıştırır. Testler mevcut izole H2 bellek veritabanlarını kullanır.
3. [Rapor denetimi](.github/scripts/ci_reports.py) güncel Surefire ve Failsafe XML kayıtlarını sayar, JaCoCo sayaçlarını okur ve sonuçları **Job Summary** bölümüne yazar. Grup başına alt sınırlar sırasıyla 30, 1, 25 ve 14 testtir. Testler yeniden düzenlenirse bu sınırlar ve grup eşleştirmeleri de gözden geçirilmelidir. Eksik, eski veya tutarsız raporlar ve atlanan testler doğrulamayı başarısız kılar. Maven erken durursa kapsam kısmi olabilir.
4. Kullanılabilir test raporu varsa Maven başarısız olsa bile aynı runner üzerinde Ollama 0.40.22 kurulur. SHA-256 kontrolü, sunucu sağlık kontrolü ve `qwen2.5-coder:3b` ile gerçek yanıt denemesinden sonra `./mvnw -B test-compile exec:java@analyze` çalışır. Raporlar arada temizlenmez. Eski rapor saptanırsa veya okunabilir test kaydı yoksa analiz atlanır. Yerel Ollama sunucusu veya API anahtarı gerekmez.

Maven, rapor denetimi, Ollama, model ve ajan durumları ayrı gösterilir. Test hatası varsa analiz başarılı olsa bile `verify` işi başarısız olur. Kurulum, model veya analiz hatası da işi başarısız kılar ve Maven sonucunu değiştirmez. Model önerileri test kanıtı sayılmaz.

### Raporlara erişim

**Actions → MenuSafe CI → ilgili çalıştırma → Summary** altında sonuç özetini ve **Artifacts** bölümünü açın. Mevcut dosyalar başarısız çalıştırmalarda da yüklenir ve 14 gün saklanır.

| Arşiv | İçerik |
|---|---|
| `test-reports` | Surefire ve Failsafe XML ve metin raporları, JaCoCo HTML dizini, XML ve CSV, varsa Selenium hata görüntüleri |
| `ai-analysis` | Ajanın yazdığı `analysis.md`. Analiz başarısızsa dosya yalnızca XML özetini ve hata açıklamasını içerebilir. |

Kapsam raporunu görüntülemek için `test-reports` arşivinin tamamını çıkarıp `site/jacoco/index.html` dosyasını açın. Rapor oluşturulmadan duran adımlar için arşiv bulunmayabilir. Yukarıdaki 70 test ve kapsam değerleri yerel çalıştırmaya aittir. Ubuntu üzerindeki ilk GitHub Actions çalıştırması henüz doğrulanmamıştır.

## Görseller ve lisanslar

[20 yerel yemek fotoğrafı](src/main/resources/static/images/meals/) Wikimedia Commons üzerinden alınmış, kırpılmış ve JPEG olarak sıkıştırılmıştır. Her görsel kendi CC BY, CC BY-SA veya CC0 koşullarına tabidir. [Kaynak ve lisans listesi](src/main/resources/static/images/meals/sources.html) eser adlarını, fotoğraf sahiplerini ve özgün bağlantıları içerir. Uygulama çalışırken [kaynak sayfası](http://localhost:8080/images/meals/sources.html) tarayıcıda açılabilir.

Fotoğraflar temsilidir. Fıstıklı Muz için yalnızca muz dilimlerinin yakın planı kullanılmıştır. Görsel yüklenemezse yerel SVG çizimi gösterilir.

## Mevcut sınırlamalar

- Yönetim paneli ve yazma işlemleri için kimlik doğrulaması veya yetkilendirme yoktur. Uygulama bu haliyle herkese açık bir ortamda yayımlanmamalıdır.
- H2 dosyası yerel geliştirme içindir. Örnek veriler gerçek restoran beyanı olarak kullanılamaz.
- Dil modeli yanlış çıkarımlar yapabilir. Öneriler, XML sonuçları ve kaynak koduyla karşılaştırılmalıdır.
- Docker, sürekli teslim ve canlı ortama dağıtım henüz yapılandırılmamıştır.
