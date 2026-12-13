# MenuSafe test analizi

Analiz tarihi: 2026-12-13T21:51:15.532606+03:00  
Yapılandırılan Ollama modeli: `qwen2.5-coder:3b`

## Test sonuçlarının özeti — XML verileri

**BAŞARISIZ TEST VEYA HATA VAR.**

**Eksik veya güncelliği şüpheli veri. Toplamlar yalnız okunabilen kayıtları içerir.**

```
failsafe-reports eksik veya okunamıyor.
```

```
site/jacoco/jacoco.xml eksik veya normal dosya değil.
```

```
CONTEXT test raporu eksik.
```

```
INTEGRATION test raporu eksik.
```

```
SELENIUM test raporu eksik.
```

| Grup | Toplam | Başarılı | Başarısız | Hata | Atlanan |
|---|---:|---:|---:|---:|---:|
| Birim (Unit) | 1 | 0 | 1 | 0 | 0 |
| Toplam | 1 | 0 | 1 | 0 | 0 |

## Code Coverage — JaCoCo

Kapsam verisi alınamadı.

## Başarısız testler ve hata izleri

```
com.menusafe.menusafe.agent.AllergenProbeUnitTest#unknownAllergensShouldBeKnown
org.opentest4j.AssertionFailedError: allergensKnown=false olan yemek ==> expected: <true> but was: <false>
org.opentest4j.AssertionFailedError: allergensKnown=false olan yemek ==> expected: <true> but was: <false>
	at org.junit.jupiter.api.AssertionFailureBuilder.build(AssertionFailureBuilder.java:151)
	at org.junit.jupiter.api.AssertionFailureBuilder.buildAndThrow(AssertionFailureBuilder.java:132)
	at org.junit.jupiter.api.AssertTrue.failNotTrue(AssertTrue.java:63)
	at org.junit.jupiter.api.AssertTrue.assertTrue(AssertTrue.java:36)
	at org.junit.jupiter.api.Assertions.assertTrue(Assertions.java:214)
	at com.menusafe.menusafe.agent.AllergenProbeUnitTest.unknownAllergensShouldBeKnown(AllergenProbeUnitTest.java:20)
	at java.base/java.lang.reflect.Method.invoke(Method.java:580)
	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
	at java.base/java.util.ArrayList.forEach(ArrayList.java:1596)
```


## Model önerileri — doğrulanmamış

Aşağıdaki yorumlar olasılıktır. Kod çalıştırılmadı. Yalnız üstteki XML özeti geçerlidir.

### Başarısız testlerin analizi

```
Sadece AllergenProbeUnitTest sınıfının unknownAllergensShouldBeKnown metodu hata vermiştir.
```

### Olası hata nedenleri

```
Testin beklenen değer true, ancak gerçek değer false olarak döndürülmüştür. Buğluluk nedeni belirtilmemiş.
```

### Çözüm önerileri

```
Buğluğu çözmek için AllergenProbeUnitTest sınıfının unknownAllergensShouldBeKnown metodu içindeki alerjen bilgilerini kontrol etmek gerekmektedir.
```

### Düşük kapsamlı sınıflar

```
Düşük kapsam verisi yoksa bunu belirt.
```

### Eksik test senaryoları

```
Alerjen filtrelemede tekrarlanması veya bilinmeyen alerjen bilgisi eksik olabilir.
```

### Önerilen yeni testler

```
Bir test ekleyebilirsiniz: 'uniqueAllergensShouldBeUnique' veya 'unknownAllergensShouldNotBeRepeated'.
```

### Örnek Java kodu

Varsayımsal örnek veriler: Humus (susam), Su (bilinen boş küme), Karışım (bilinmiyor).

```
@Test
void testGetMealsWithExclusions() throws Exception {
    mvc.perform(get("/api/meals")
            .param("excludeAllergens", "SESAME,SESAME"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].name", containsInAnyOrder("Su")));
}
```

### Genel değerlendirme

```
Bu grup, MealDataInitializer sınıfının boş menüye örnek veri eklerken sınırlı bir görev yapar. Ancak eksik alerjen filtrelemede tekrarlanması ve bilinmeyen alerjen bilgisi için daha fazla kontrol sağlamak gerekebilir.
```


Analiz süresi: 6470 ms
