# MenuSafe — Akıllı Menü ve Alerjen Kontrol Sistemi

MenuSafe, restoran menüsünü yemek adı, içerik, kategori, beslenme tercihi ve alerjen bilgilerine göre filtreleyen bir Spring Boot uygulamasıdır. Proje, yazılım test otomasyonu dersi kapsamında aynı iş kuralının birim, REST API ve tarayıcı düzeyinde nasıl sınandığını ve yerel bir dil modelinin test raporlarını nasıl yorumladığını incelemek için geliştirilmiştir.

**Son yerel doğrulama** · [101 testin tamamı başarılı](#test-otomasyonu-ve-kanıtlar) · Satır kapsamı **%81,29** · Dal kapsamı **%94,44** · Metot kapsamı **%93,94**

[Canlı menü](https://menusafe-vusi.onrender.com) · [Yemek API'si](https://menusafe-vusi.onrender.com/api/meals)

> **Alerjen uyarısı** — Örnek veriler gerçek restoran alerjen beyanı değildir. Menü ve görseller alerjen güvenliğini garanti etmez.

## Özellikler

**Menü (`/`)**

- Yemek adında ve malzemelerde arama, kategori ve beslenme türüyle birlikte filtreleme.
- 14 alerjen arasından bir veya birden fazla seçim, sonuç sayacı ve filtreleri sıfırlama.
- Mobil ve masaüstü ekranlarda fotoğraflı yemek kartları, Türk lirası cinsinden fiyat ve ayrıntı penceresi.

**Yönetim paneli (`/admin`)**

- Yönetici oturumu açma ve güvenli çıkış.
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

Uygulamayı [Docker Compose ile](#docker-compose-ile-yerel-kurulum) veya doğrudan Java ile çalıştırabilirsiniz. İki yöntem farklı H2 veritabanları kullanır.

### Java ile yerel kurulum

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
| [Yönetim paneli](http://localhost:8080/admin) | Yönetici girişi ve yemek yönetimi |
| [REST API](http://localhost:8080/api/meals) | JSON biçiminde menü |

Geliştirme verileri `./data/menusafe.mv.db` dosyasında tutulur. Uygulama başlarken yemek tablosu boşsa 20 örnek kayıt eklenir. Tüm yemekler silinirse sonraki başlatmada örnekler yeniden yüklenir. Testlerde ayrı, bellek içi H2 veritabanları kullanılır.

### Yönetici hesabı ve oturum güvenliği

Menüyü görüntülemek, aramak ve filtrelemek için hesap gerekmez. Spring Security, `/admin` sayfasını ve yemek yazma işlemlerini sunucuda `ADMIN` rolüyle sınırlar. İki ortam değişkeni de boşsa uygulama yönetici hesabı olmadan açılır. Hazır parola veya kayıt ekranı yoktur.

Yönetici hesabı olmadan başlatmak için iki değişkenin de tanımsız olduğu bir terminalde `./mvnw spring-boot:run` çalıştırın. Bu durumda menü ve okuma API'si açıktır. Yönetim paneli giriş ister ve yemek ekleme, düzenleme, silme işlemleri engellenir.

Yönetimi etkinleştirmek için aşağıdaki komutları proje kökünde **Bash veya zsh** ile çalıştırın. Parola ekranda veya komut geçmişinde görünmez. Alt kabukta ayarlanan değerler uygulama kapandığında ana kabuğa aktarılmaz.

```bash
(
  printf 'Yönetici adı: '
  IFS= read -r MENUSAFE_ADMIN_USERNAME
  printf 'Yönetici parolası: '
  IFS= read -rs MENUSAFE_ADMIN_PASSWORD
  printf '\n'
  export MENUSAFE_ADMIN_USERNAME MENUSAFE_ADMIN_PASSWORD
  ./mvnw spring-boot:run
)
```

- Benzersiz, rastgele bir parola kullanın. Parola en az 16 Unicode kod noktası ve UTF-8 olarak en fazla 72 bayt olmalıdır. Örneğin `ş` bir kod noktası ve iki bayttır. Tek değişken girilirse veya parola bu koşulları sağlamazsa başlatma durur.
- Yönetici hesabı bellekte tutulur. Uygulama başlangıçta parolayı BCrypt ile özetler. H2'ye kullanıcı kaydı yazılmaz. Parolayı değiştirmek için ortam değerini yenileyip uygulamayı yeniden başlatın. Gerçek parolayı kaynak koduna, testlere veya Git'e eklemeyin.
- [Yönetim paneli](http://localhost:8080/admin) oturum yoksa `/login` sayfasına yönlendirir. **Çıkış yap** düğmesi CSRF korumalı `POST /logout` ile oturumu sonlandırır. Oturum süresi dolduğunda paneli yenileyip yeniden giriş yapın.
- Testler ayrı bellek veritabanları ve çalıştırma sırasında üretilen geçici bir yönetici parolası kullanır. CI için yönetici sırrı gerekmez.

## Docker Compose ile yerel kurulum

macOS Apple Silicon için [Docker Desktop'ın Apple Silicon sürümünü](https://docs.docker.com/desktop/setup/install/mac-install/) kurup açın. Ubuntu için [Docker Engine ve Compose eklentisini](https://docs.docker.com/engine/install/ubuntu/) kurun. Docker ile çalıştırmak için bilgisayarda ayrıca JDK, Maven veya Ollama gerekmez.

Proje kökünde Docker motorunu ve Compose sürümünü kontrol edin. İlk derlemede taban imajlarını ve Maven bağımlılıklarını indirmek için internet erişimi gerekir.

```sh
docker version
docker compose version
docker compose config --quiet
docker compose up -d --build --wait
docker compose ps
curl -fsS http://127.0.0.1:8080/api/meals
```

[Menü](http://127.0.0.1:8080/) yalnızca yerel makineye açılır. Yönetici değişkenleri tanımlı değilse menü çalışır ve yazma işlemleri kapalı kalır. 8080 kullanımda ise `MENUSAFE_PORT=8081 docker compose up -d --build --wait` ile başlatın ve tarayıcıda 8081 portunu kullanın. Container içindeki port her zaman 8080'dir.

### Yöneticiyle çalıştırma

Compose, `MENUSAFE_ADMIN_USERNAME` ve `MENUSAFE_ADMIN_PASSWORD` değerlerini çalışma anında alır. Bunları terminal ortamından verebilir veya yerel geliştirme için [.env.example](.env.example) dosyasından özel bir `.env` oluşturabilirsiniz. Aşağıdaki komut mevcut dosyanın üzerine yazmaz.

```sh
(umask 077 && cp -n .env.example .env)
```

Dosyayı bir editörde açın ve [yönetici hesabı kurallarına](#yönetici-hesabı-ve-oturum-güvenliği) uygun iki değeri de doldurun. `$` gibi özel karakterlerin Compose tarafından yorumlanmaması için değeri tek tırnak içine alın. Terminalde dışa aktarılan değişkenler `.env` değerlerinden önceliklidir. Değişiklikleri uygulayıp [yönetim paneline](http://127.0.0.1:8080/admin) giriş yapın.

```sh
docker compose up -d --build --force-recreate --wait
docker compose logs --tail=80 menusafe
```

`.env` düz metindir. Git ve Docker derleme bağlamının dışındadır. Dosyayı, değişkenleri gösteren `docker compose config` çıktısını veya ham `docker inspect` çıktısını paylaşmayın. Docker erişimi olan kişiler container ortam değişkenlerini görebilir.

### H2 verisini koruma

Compose, `menu-data` adlı volume'ü `/app/data` dizinine bağlar. H2 dosyası `/app/data/menusafe.mv.db` içinde kalır. Bilgisayardaki `./data` klasörü bağlanmaz. Aynı Compose proje adını kullanarak aşağıdaki komutlarla container'ı kaldırıp kayıtları koruyarak yeniden başlatabilirsiniz.

```sh
docker compose down
docker compose up -d --wait
```

**Dikkat:** `docker compose down --volumes` bu projedeki kalıcı H2 verisini de siler. Kayıtları korumak için `--volumes` kullanmayın.

### İmaj ve sağlık kontrolü

[Dockerfile](Dockerfile) ilk aşamada Temurin JDK 21 ve Maven Wrapper ile çalıştırılabilir JAR üretir. Maven önbelleği BuildKit üzerinde tutulur. İkinci aşamada Temurin JRE 21 Alpine üzerine yalnızca uygulama JAR'ı kopyalanır. İşlem `10001:10001` kimliğiyle çalışır. Sağlık kontrolü her 15 saniyede bir container içinden `GET /api/meals` çağırarak uygulamanın ve H2 sorgusunun yanıt verdiğini kontrol eder.

Linux ARM64 ve AMD64 imajları desteklenir. Apple Silicon'da ARM64 doğal olarak, AMD64 ise emülasyonla sınandı. İmaj derlemesi testleri atlar. [Otomatik testler](#test-otomasyonu-ve-kanıtlar) ve gerçek Ollama analizi mevcut CI akışında ayrı çalışır.

## Teknolojiler ve mimari

| Katman | Teknolojiler |
|---|---|
| Uygulama | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Security, Jakarta Validation |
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
│   │   ├── config/                 Güvenlik ve örnek menü verileri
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

İki GET uç noktası herkese açıktır. POST, PUT ve DELETE için yönetici oturumu ve geçerli CSRF belirteci gerekir. Panel, Thymeleaf'in sağladığı belirteci `_csrf_header` meta etiketinde belirtilen başlıkla gönderir. Geçerli belirteçle oturumsuz yazma isteği `401`, yetersiz rol veya eksik/geçersiz belirteç `403` döndürür. CSRF denetimi önce çalıştığı için belirteçsiz anonim istek de `403` alabilir.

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

2 Ocak 2027 tarihinde geçici negatif senaryo testi kaldırıldıktan sonra Java 21 ile yerelde **101 test geçti**. Başarısız, hatalı veya atlanmış test yoktu. [Arşivlenen 70 testlik rapor](docs/test-evidence/analysis.md) güvenlik entegrasyonundan önceki sürüme aittir.

| Test grubu | Adet | Doğrulanan davranış |
|---|---:|---|
| Uygulama birim testleri | 20 | Servis işlemleri, DTO dönüşümleri, doğrulama ve sınır değerleri |
| Güvenlik birim testleri | 8 | Eksik kimlik bilgileri, Unicode ve UTF-8 sınırları, BCrypt doğrulaması ve yönetici rolü |
| AI Agent birim testleri | 10 | XML ayrıştırma, sayaçlar, güvenilmeyen girdi ve bağlantı hataları |
| Spring Context Test | 1 | Uygulama bağlamının yüklenmesi |
| Yemek API entegrasyonu | 25 | MockMvc, REST API, JPA ve H2 üzerinden CRUD, filtreler ve hata yanıtları |
| Güvenlik entegrasyonu | 16 | Oturum, roller, CSRF ve yönetim işlemleri |
| Yönetici hesabı olmadan entegrasyon | 5 | Menü ve arama açık kalır, yönetici girişi ve API yazma işlemleri engellenir |
| Selenium E2E Test | 16 | Chrome üzerinden menü, yönetim, hatalı giriş ve çıkış akışları |
| **Toplam** | **101** | **101 başarılı** |

JUnit 5 birim testlerini, JUnit 6 ise Spring bağlamı, entegrasyon ve E2E testlerini çalıştırır. Selenium Manager, Chrome ve ChromeDriver'ı yönetir. İlk indirme için ağ erişimi gerekebilir. E2E testleri uygulamayı rastgele portta başlatır ve her testten sonra tarayıcıyı ve test verilerini temizler.

```sh
# Birim ve Spring Context testleri
./mvnw clean test

# Tüm testler ve birleşik JaCoCo raporu
./mvnw -B clean verify -Dheadless=true

# Yalnız Selenium testleri, görünür Chrome penceresiyle
./mvnw test-compile failsafe:integration-test failsafe:verify -Dit.test=MenuSafeE2EIT -Dheadless=false
```

### JaCoCo sonuçları

| Ölçüt | Kapsanan / toplam | Oran |
|---|---:|---:|
| Satır (Line Coverage) | 139 / 171 | %81,29 |
| Dal (Branch Coverage) | 34 / 36 | %94,44 |
| Metot (Method Coverage) | 62 / 66 | %93,94 |

JaCoCo uygulamanın Java kodunu ölçer. Tarayıcıdaki JavaScript ve test kaynaklarındaki analiz ajanı bu oranlara dahil değildir. `verify` sonrasında rapor `target/site/jacoco/index.html` konumundadır. Test çıktıları `target/surefire-reports/` ve `target/failsafe-reports/` altında, hata ekran görüntüleri varsa `target/screenshots/` altında bulunur.

## Yerel yapay zekâ ile test analizi

Ajan, Surefire ve Failsafe XML dosyalarını okuyup test sayılarını ve JaCoCo oranlarını Java ile hesaplar. Ollama üzerinden çalışan `qwen2.5-coder:3b` modeli hata izlerini yorumlar ve yeni test örnekleri önerir. Model çıktıları doğrulanmış sonuçlardan ayrı gösterilir. Ajan önerilen kodu otomatik olarak çalıştırmaz veya kaynak dosyalarına yazmaz.

Ollama kurulu olmalıdır. Sunucu çalışmıyorsa ayrı bir terminalde `ollama serve` başlatın. Modeli ilk kullanımda indirin.

```sh
ollama pull qwen2.5-coder:3b
./mvnw clean verify -Dheadless=true
./mvnw -B test-compile exec:java@analyze
```

Testler başarısız olursa da son komutu ayrıca çalıştırabilirsiniz. Arada `clean` çalıştırmak hata kanıtlarını siler. Ajanın çıkış kodu analiz işlemini, Maven test komutunun çıkış kodu test sonucunu ifade eder.

Varsayılan adres `http://localhost:11434`, çıktı dosyası `target/ai-reports/analysis.md` şeklindedir. Normal testlerde Ollama bağlantısı taklit edilir. API anahtarı gerekmez. Model, adres ve zaman aşımı seçenekleri için [ajan kullanım kılavuzuna](AI-ANALYSIS.md) bakın.

### Arşivlenen analizler

- [Başarılı çalıştırmanın analizi](docs/test-evidence/analysis.md) — Test grupları, kapsam oranları ve model önerileri. Modelin tekrarlanan alerjenlerle geçersiz beslenme türü arasında kurduğu ilişki testlerle doğrulanmamıştır.
- [Kasıtlı başarısızlık analizi](docs/test-evidence/failure-analysis.md) — Geçici bir test, `allergensKnown=false` değeri için yanlışlıkla `true` bekleyecek şekilde tasarlandı. Model sınıfı, metodu ve değer uyuşmazlığını belirledi.
- [Orijinal Surefire hata çıktısı](docs/test-evidence/failure-surefire.txt) — İzole deneyde Maven çıkış kodu `1` oldu. Geçici test sonrasında kaldırıldı ve 70 testlik toplama dahil edilmedi.

## GitHub Actions ve Render ile CI/CD

[MenuSafe CI](.github/workflows/ci.yml) her dala yapılan push işleminde, `main` hedefli pull request açıldığında, yeniden açıldığında veya yeni commit ile güncellendiğinde çalışır. Manuel çalıştırmak için workflow varsayılan dala eklendikten sonra [Actions → MenuSafe CI](https://github.com/elifiremm/MenuSafe/actions/workflows/ci.yml) sayfasından **Run workflow** seçilir.

### Doğrulama akışı

1. `verify` işi GitHub tarafından sağlanan Ubuntu 24.04 ortamında Temurin JDK 21 kurar, Maven bağımlılıklarını önbelleğe alır ve Chrome ile ChromeDriver sürümlerini kontrol eder. Depo izni `contents: read` ile sınırlıdır.
2. `./mvnw -B clean verify -Dheadless=true` komutu birim, Spring Context, entegrasyon ve Selenium testlerini çalıştırır. Testler mevcut izole H2 bellek veritabanlarını kullanır.
3. [Rapor denetimi](.github/scripts/ci_reports.py) güncel Surefire ve Failsafe XML kayıtlarını sayar, JaCoCo sayaçlarını okur ve sonuçları **Job Summary** bölümüne yazar. Grup başına alt sınırlar 38 birim, 1 Spring Context, 46 entegrasyon ve 16 Selenium testidir. Testler yeniden düzenlenirse bu sınırlar ve grup eşleştirmeleri de gözden geçirilmelidir. Eksik, eski veya tutarsız raporlar ve atlanan testler doğrulamayı başarısız kılar. Maven erken durursa kapsam kısmi olabilir.
4. Kullanılabilir test raporu varsa Maven başarısız olsa bile aynı runner üzerinde Ollama 0.40.22 kurulur. SHA-256 kontrolü, sunucu sağlık kontrolü ve `qwen2.5-coder:3b` ile gerçek yanıt denemesinden sonra `./mvnw -B test-compile exec:java@analyze` çalışır. Raporlar arada temizlenmez. Eski rapor saptanırsa veya okunabilir test kaydı yoksa analiz atlanır. Yerel Ollama sunucusu veya API anahtarı gerekmez.

Maven, rapor denetimi, Ollama, model ve ajan durumları ayrı gösterilir. Test hatası varsa analiz başarılı olsa bile `verify` işi başarısız olur. Kurulum, model veya analiz hatası da işi başarısız kılar ve Maven sonucunu değiştirmez. Model önerileri test kanıtı sayılmaz.

### Raporlara erişim

**Actions → MenuSafe CI → ilgili çalıştırma → Summary** altında sonuç özetini ve **Artifacts** bölümünü açın. Mevcut dosyalar başarısız çalıştırmalarda da yüklenir ve 14 gün saklanır.

| Arşiv | İçerik |
|---|---|
| `test-reports` | Surefire ve Failsafe XML ve metin raporları, JaCoCo HTML dizini, XML ve CSV, varsa Selenium hata görüntüleri |
| `ai-analysis` | Ajanın yazdığı `analysis.md`. Analiz başarısızsa dosya yalnızca XML özetini ve hata açıklamasını içerebilir. |

Kapsam raporunu görüntülemek için `test-reports` arşivinin tamamını çıkarıp `site/jacoco/index.html` dosyasını açın. Rapor oluşturulmadan duran adımlar için arşiv bulunmayabilir. Spring Security entegrasyonu sonrasındaki Ubuntu çalıştırmasında 101 test ve gerçek model analizi başarıyla tamamlandı. Docker imajı bu CI işinde oluşturulmaz.

### Render yapılandırması

1. Render Web Service'i GitHub'daki MenuSafe deposunun `main` dalına bağlayın. Docker çalışma ortamını ve kökteki [Dockerfile](Dockerfile) dosyasını kullanın. **Auto-Deploy** ayarını **Off** tutun. Böylece push işlemi CI tamamlanmadan bağımsız dağıtım başlatmaz.
2. Yönetici hesabı için `MENUSAFE_ADMIN_USERNAME` ve `MENUSAFE_ADMIN_PASSWORD` değerlerini Render ortamında yönetin. Render'ın sağladığı [`RENDER_GIT_COMMIT`](https://render.com/docs/environment-variables) değerini elle tanımlamayın.
3. Render servis ayarlarındaki [Deploy Hook](https://render.com/docs/deploy-hooks) adresini GitHub deposunda **Settings → Secrets and variables → Actions → Repository secrets** altında `RENDER_DEPLOY_HOOK_URL` adıyla saklayın. Render'ın verdiği özgün adresi kullanın. Commit parametresini workflow ekler. Adresi dosyalara veya günlüklere yazmayın.

### Dağıtım koşulları ve doğrulama

`main` dalına push → `verify` → güncel commit kontrolü → Render isteği → canlı sürüm ve API kontrolü.

- `deploy` işi yalnızca `main` push'unda `verify` bütünüyle başarılı olursa çalışır. Pull request, diğer dallar, manuel çalıştırma, dal silme, iptal veya CI hatasında dağıtım başlatılmaz.
- `menusafe-render-production` grubu aynı anda tek dağıtım işine izin verir. Yeni push devam eden işi iptal etmez. İş başladığında `main` ilerlemişse eski commit atlanır. Hook isteği doğrulanmış tam `GITHUB_SHA` değerini `ref` olarak gönderir. Kontrolden sonra yeni bir push gelse bile hedef değişmez.
- Secret yalnızca hook adımına verilir. HTTP 200 başlatmayı, 202 sıraya alınmayı bildirir. Diğer durum kodları ve bağlantı hataları işi başarısız kılar. Belirsiz ağ sonucunda otomatik tekrar yapılmaz. Önce Render **Events** ekranını kontrol edin.
- Kabul sonrası yaklaşık 15 dakika boyunca ana sayfanın HTTP 200 yanıtındaki `X-MenuSafe-Commit` başlığı hedef SHA ile karşılaştırılır. Ardından `GET /api/meals` yanıtının JSON dizisi olduğu denetlenir. Eski sürümün erişilebilir kalması tek başına yeterli değildir. Süre dolarsa `deploy` başarısız olur. Sonuçları GitHub **Job Summary** ve Render **Events** üzerinden inceleyin.
- Bu kontrol hedef sürümün canlı istekleri yanıtladığını gösterir. Aynı SHA yeniden dağıtılıyorsa iki dağıtımı ayırt edemez. Hook kabul edildikten sonra GitHub işini iptal etmek Render'daki işlemi geri almaz.

### CI/CD doğrulama sonuçları

| Senaryo | Test sonucu | Dağıtım ve canlı sürüm |
|---|---|---|
| [#4 — Başarılı push](https://github.com/elifiremm/MenuSafe/actions/runs/53186869849) | 101 test geçti. Ollama analizi ve rapor denetimi tamamlandı. | Render CD başarılı oldu. Ana sayfanın `X-MenuSafe-Commit` başlığı gönderilen `91a47e4` commit'iyle eşleşti. |
| [#5 — Kasıtlı test hatası](https://github.com/elifiremm/MenuSafe/actions/runs/53187968372) | Mevcut 101 test geçti. Eklenen geçici JUnit testi başarısız oldu. AI Agent çalıştı ve iki rapor arşivi yüklendi. | `verify` başarısız oldu. Render CD atlandı ve hook çalışmadı. Canlı sürüm `91a47e4` olarak kaldı. |

[Negatif senaryo kanıtları](docs/test-evidence/cd-negative.md) tam SHA değerlerini, GitHub iş kayıtlarını, test sayılarını, model yorumunun değerlendirmesini ve canlı ölçümleri içerir. Dağıtım sonucunu doğrulamak için GitHub iş kaydı ve canlı SHA kullanılır. Modelin olası nedenler hakkındaki yorumu bu kayıtlarla çelişebilir.

Geçici test kaldırıldı. Geri dönüş commit'inin `verify` ve `Render CD` sonuçları [MenuSafe CI çalıştırmalarında](https://github.com/elifiremm/MenuSafe/actions/workflows/ci.yml) commit SHA ile izlenebilir.

### Ücretsiz Render planında veri kalıcılığı

[Render Free web servisi](https://render.com/docs/free) 15 dakika gelen trafik almazsa uykuya geçer. İlk istekte uyanması yaklaşık bir dakika sürebilir. Dosya sistemi geçicidir. Uykuya geçiş, yeniden başlatma veya yeni dağıtım sırasında H2 dosyasındaki eklemeler, düzenlemeler ve silmeler kaybolabilir. Boş veritabanıyla başlandığında örnek menü yeniden yüklenir.

**Kalıcı menü verilerini yalnızca bu serviste saklamayın.** Yerel Compose volume'ü Render'a taşınmaz. Ücretsiz web servisine kalıcı disk bağlanamaz. Kalıcılık için harici kalıcı veritabanı veya kalıcı disk destekleyen bir plan gerekir.

## Görseller ve lisanslar

[20 yerel yemek fotoğrafı](src/main/resources/static/images/meals/) Wikimedia Commons üzerinden alınmış, kırpılmış ve JPEG olarak sıkıştırılmıştır. Her görsel kendi CC BY, CC BY-SA veya CC0 koşullarına tabidir. [Kaynak ve lisans listesi](src/main/resources/static/images/meals/sources.html) eser adlarını, fotoğraf sahiplerini ve özgün bağlantıları içerir. Uygulama çalışırken [kaynak sayfası](http://localhost:8080/images/meals/sources.html) tarayıcıda açılabilir.

Fotoğraflar temsilidir. Fıstıklı Muz için yalnızca muz dilimlerinin yakın planı kullanılmıştır. Görsel yüklenemezse yerel SVG çizimi gösterilir.

## Mevcut sınırlamalar

- Tek yönetici hesabı vardır. Oturum çerezleri, gizli bilgi yönetimi ve giriş denemesi sınırları yayın ortamında ayrıca değerlendirilmelidir.
- Ücretsiz Render ortamında H2 verileri geçicidir. Örnek veriler gerçek restoran beyanı olarak kullanılamaz.
- Dil modeli yanlış çıkarımlar yapabilir. Öneriler, XML sonuçları ve kaynak koduyla karşılaştırılmalıdır.
- Docker Compose yapılandırması yerel kullanım içindir. Render, Dockerfile üzerinden imajı kendi ortamında oluşturur.
