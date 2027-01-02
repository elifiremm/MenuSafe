# Başarısız testin Render dağıtımını engellemesi

## GitHub Actions kayıtları

| Çalıştırma | Commit | verify | Render CD |
|---|---|---|---|
| [#4](https://github.com/elifiremm/MenuSafe/actions/runs/53186869849) | `91a47e461f1b80539a31a917116f687f776602c2` | success | success |
| [#5](https://github.com/elifiremm/MenuSafe/actions/runs/53187968372) | `7d5549992ead9956d7099e72bda699f9847661dc` | [failure](https://github.com/elifiremm/MenuSafe/actions/runs/53187968372/job/164706512751) | [skipped](https://github.com/elifiremm/MenuSafe/actions/runs/53187968372/job/164708005912) |

[Negatif commit](https://github.com/elifiremm/MenuSafe/commit/7d5549992ead9956d7099e72bda699f9847661dc) yalnızca geçici `DeploymentGateIT` sınıfını ekledi. Java 21 ile yerelde yalnız bu testi çalıştıran Maven komutu 1 döndürdü.

```sh
./mvnw -B -Dit.test=DeploymentGateIT clean test-compile failsafe:integration-test failsafe:verify
```

GitHub Actions #5, 1 Ocak 2027 tarihinde 19:28:43–19:32:40 UTC arasında çalıştı. Maven testi ve XML sonuç denetimi başarısız oldu. `deploy` işinin `needs: verify` ve başarı koşulu nedeniyle GitHub API'de Render CD için `conclusion: skipped` ve `steps: []` kaydedildi. Bu işteki Deploy Hook adımı hiç çalışmadı. Bu kanıtın kapsamı ilgili GitHub Actions çalıştırmasıdır.

## Surefire ve Failsafe XML sayımları

| Grup | Toplam | Geçti | Başarısız | Hata | Atlandı |
|---|---:|---:|---:|---:|---:|
| Birim | 38 | 38 | 0 | 0 | 0 |
| Spring Context | 1 | 1 | 0 | 0 | 0 |
| Entegrasyon | 47 | 46 | 1 | 0 | 0 |
| Selenium | 16 | 16 | 0 | 0 | 0 |
| **Toplam** | **102** | **101** | **1** | **0** | **0** |

Tek hata `DeploymentGateIT.intentionalFailureForDeploymentBlockingVerification` metodunda, satır 10'daki kasıtlı `Assertions.fail` çağrısıydı. Mevcut 101 test geçti. Failsafe doğrulaması derlemeyi durdurduğu için #5 kapsam raporu kısmidir.

## Gerçek ajan çıktısının değerlendirilmesi

Ollama ve `qwen2.5-coder:3b` analizi ile iki artifact yüklemesi başarılı oldu. Ajanın raporladığı analiz süresi 101,303 saniyeydi. Model doğru sınıf ve metodu buldu, çözüm bölümünde hatanın kasıtlı ve geçici olduğunu belirtti. Ancak olası neden olarak şu yorumu yaptı.

> Testin beklenen davranışını karşılamadı. Render CD atlanması gerekiyor ancak bu durum gerçekleşmedi.

Bu çıkarım **yanlış**. Ajan test raporlarını incelediğinde sonraki işin sonucu henüz belli değildi. GitHub iş kaydı CD'nin atlandığını doğruluyor. Model somut bir uygulama düzeltmesi sunmadı. Doğru geri dönüş yalnızca geçici testi kaldırmaktır.

İndirilen arşivlerin SHA-256 özetleri GitHub kayıtlarıyla karşılaştırıldı. Arşivler saklama süresi sonunda silinebilir.

| Artifact | Kimlik | SHA-256 |
|---|---|---|
| test-reports | 18420438372 | `a522cfc6a390609b56e4b567302a86eeba3e095c33217d05768b68e592dee05a` |
| ai-analysis | 18421061445 | `be55442efec6c07737a4d92b1b2a8bea07fb6668043ac92ecd7e2079ddd11cf1` |

## Canlı sürüm ölçümleri

[Canlı ana sayfa](https://menusafe-vusi.onrender.com/) için HTTP durumu, menü bileşeni ve `X-MenuSafe-Commit` başlığı kontrol edildi.

| Zaman (UTC) | HTTP | SHA |
|---|---|---|
| 2027-01-01 19:28:09, negatif push öncesi | 200 | `91a47e461f1b80539a31a917116f687f776602c2` |
| 2027-01-02 07:17:14, geri dönüş push'u öncesi | 200 | `91a47e461f1b80539a31a917116f687f776602c2` |

#5 sonrasındaki ilk GET isteği 110 saniyede zaman aşımına uğradı. Tekrarda önceki başarılı commit görüldü. Bu iki ölçüm kesintisiz erişim kanıtı değildir.
