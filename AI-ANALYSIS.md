# MenuSafe test analizi

Java 21 ve Maven Wrapper kullanılır. Ollama yalnız analiz komutunda gereklidir.
Sunucu açık değilse ayrı bir terminalde `ollama serve` çalıştırın.
Model yerelde yoksa `ollama pull qwen2.5-coder:3b` ile indirin.

```sh
./mvnw clean verify -Dheadless=true
./mvnw test-compile exec:java@analyze
```

Testler başarısız olsa da ikinci komutu ayrı çalıştırabilirsiniz. Arada `clean`
çalıştırmayın. Analiz komutu testleri tekrarlamaz. Çıkış kodu yalnızca analizin
çalışıp çalışmadığını gösterir. Test sonucu için ilk komutun çıkış kodunu kullanın.

## Ayarlar

Ortam değişkenleri veya aynı isimle Maven `-D` parametreleri kullanılabilir.
Maven parametresi önceliklidir.

| Ad | Varsayılan | Anlam |
|---|---|---|
| OLLAMA_URL | http://localhost:11434 | Ollama temel adresi |
| OLLAMA_MODEL | qwen2.5-coder:3b | Yerel model |
| OLLAMA_CONNECT_TIMEOUT | 5 | Bağlantı süresi, saniye |
| OLLAMA_TIMEOUT | 180 | Her model isteği için zaman sınırı, saniye |

## Raporu yorumlama

`target/ai-reports/analysis.md` her çalıştırmada yenilenir. `clean` tüm
`target` dizinini siler. Saklamak istediğiniz raporların kopyasını alın.
Java, Surefire ve Failsafe TEST-*.xml dosyalarını ve JaCoCo kök sayaçlarını
okur. Bozuk veya tutarsız XML toplamdan çıkarılır. 24 saatten eski, en yeni
rapordan 10 dakikadan fazla geride kalan veya ilgili test kaynağından eski
dosyalar işaretlenir. Bu eşikler aynı derlemeye ait olmayı garanti etmez.
Şüpheli dosyalar toplamda tutulur. Tam karşılaştırma için temiz verify kullanın.

Model girdisi test adlarını, sayaçları, düşük satır kapsamlı sınıfları ve
sınırlı hata bilgilerini içerebilir. Yalnız güvenilir bir Ollama adresi kullanın.
İlk 150 test adı ve ilk 8 hata modele iletilir. Hata izlerinden uygulama
ve neden satırları seçilir. Modelin yazdığı örnekler doğrulanmamıştır.
Ajan bu kodu çalıştırmaz ve proje kaynaklarını değiştirmez. Ollama hatasında
XML özeti korunur ve analiz komutu hata verir.
