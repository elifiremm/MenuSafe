# MenuSafe test analizi

Analiz tarihi: 2026-12-13T21:57:23.984838+03:00  
Yapılandırılan Ollama modeli: `qwen2.5-coder:3b`

## Test sonuçlarının özeti — XML verileri

| Grup | Toplam | Başarılı | Başarısız | Hata | Atlanan |
|---|---:|---:|---:|---:|---:|
| Birim (Unit) | 30 | 30 | 0 | 0 | 0 |
| Spring Context | 1 | 1 | 0 | 0 | 0 |
| Entegrasyon (Integration) | 25 | 25 | 0 | 0 | 0 |
| Selenium E2E | 14 | 14 | 0 | 0 | 0 |
| Toplam | 70 | 70 | 0 | 0 | 0 |

## Code Coverage — JaCoCo

- INSTRUCTION: 659/1031 (%63,92)
- BRANCH: 18/20 (%90,00)
- LINE: 98/130 (%75,38)
- COMPLEXITY: 59/64 (%92,19)
- METHOD: 50/54 (%92,59)
- CLASS: 15/16 (%93,75)

### Satır kapsamı %80 altında kalan sınıflar

- com.menusafe.menusafe.MenusafeApplication: 1/3 (%33,33)
- com.menusafe.menusafe.config.MealDataInitializer: 0/30 (%0,00)

## Başarısız testler ve hata izleri

Okunan XML dosyalarında hata kaydı bulunmadı.

## Model önerileri — doğrulanmamış

Aşağıdaki yorumlar olasılıktır. Kod çalıştırılmadı. Yalnız üstteki XML özeti geçerlidir.

### Başarısız testlerin analizi

Okunan kayıtlarda hata yok.

### Olası hata nedenleri

Okunan kayıtlarda hata yok.

### Çözüm önerileri

Okunan kayıtlarda hata yok.

### Düşük kapsamlı sınıflar

```
Test etmek için, bir boş H2 veritabanı ve var olan bir yemek ile MenusafeApplication.main'ini başlatın. Daha sonra MealDataInitializer.afterSingletonsInstantiated yöntemini çağırarak yemekleri seed edin. Bu şekilde, ilk başlangıçta yemekler eklenirken duplicate yemekler oluşmamalıdır. Sonra, veritabanını temizleyerek MenusafeApplication.main'ini tekrar başlatın ve MealDataInitializer.afterSingletonsInstantiated yöntemini çağırarak yemekleri seed edin. Bu şekilde, ikinci başlangıçta duplicate yemekler oluşmamalıdır.
```

### Eksik test senaryoları

```
Tekrarlı parametre ve bilinmeyen alerjen testlerinde, aynı alerjen değerinin iki kere yazılması durumunda "rejectsInvalidDietType" hatası oluşur. Bu hatada, sistem aynı alerjeni birden fazla kez kontrol ederken yanlış bir işlem yapar ve sonuç olarak hatalı bir diet tipini reddeder.
```

### Önerilen yeni testler

```
JUnit MockMvc ile GET /api/meals?excludeAllergens=SESAME,SESAME için test senaryosu: "Kanıt (JSON): ["rejectsNullAllergenInsideSet","acceptsZeroPriceAndUnknownAllergens","fromPreservesAllFieldsAndWarnsAboutIncompleteAllergenData","responseRetainsOriginalAllergensAfterEntityUpdate","updateReplacesFieldsAndAllergensOnExistingMeal","excludesMultipleAllergensAndUnknownMeals","filtersVeganAndVegetarianMeals","resetsFiltersAfterEmptySearch","excludesOneAllergen","filtersByCategory","getListsAllMealsIncludingUnknownAllergensWithoutDuplicates","getReturnsMealDetailsAndAllergenNotice","putUpdatesSameRowAndReplacesAllergens","postRejectsInvalidDietType","singleExclusionRejectsMealsEvenWhenTheyHaveOtherAllergens","veganFilterReturnsOnlyVeganMeals","repeatedParametersExcludeAnyMatchingAllergen","blankSearchAndEmptyExclusionsLeaveResultsUnfiltered","commaSeparatedExclusionsKeepKnownEmptyAllergenSets","searchCategoryDietAndAllergenConditionsMustAllMatch","exclusionHidesUnknownAndPartiallyDeclaredAllergens","vegetarianFilterIncludesVeganMealsButNotMeat"]" JUnit MockMvc ile GET /api/meals?excludeAllergens=SESAME,SESAME için test senaryosu: "Kanıt (JSON): ["rejectsNullAllergenInsideSet","acceptsZeroPriceAndUnknownAllergens","fromPreservesAllFieldsAndWarnsAboutIncompleteAllergenData","responseRetainsOriginalAllergensAfterEntityUpdate","updateReplacesFieldsAndAllergensOnExistingMeal","excludesMultipleAllergensAndUnknownMeals","filtersVeganAndVegetarianMeals","resetsFiltersAfterEmptySearch","excludesOneAllergen","filtersByCategory","getListsAllMealsIncludingUnknownAllergensWithoutDuplicates","getReturnsMealDetailsAndAllergenNotice","putUpdatesSameRowAndReplacesAllergens","postRejectsInvalidDietType","singleExclusionRejectsMealsEvenWhenTheyHaveOtherAllergens","veganFilterReturnsOnlyVeganMeals","repeatedParametersExcludeAnyMatchingAllergen","blankSearchAndEmptyExclusionsLeaveResultsUnfiltered","commaSeparatedExclusionsKeepKnownEmptyAllergenSets","searchCategoryDietAndAllergenConditionsMustAllMatch","exclusionHidesUnknownAndPartiallyDeclaredAllergens","vegetarianFilterIncludesVeganMealsButNotMeat"]"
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
Test edilen satırlar, doğru yemek allergiesi filtrelemesini garanti etmez çünkü bazı sınıflarda eksik kod veya hatalı yapılandırma var. Yemek allergiesi kontrolü için en önemli test önceliği "com.menusafe.menusafe.config.MealDataInitializer" sınıfının eksik kodu ve yapılandırmasını denetleme olmalıdır.
```


Analiz süresi: 14536 ms
