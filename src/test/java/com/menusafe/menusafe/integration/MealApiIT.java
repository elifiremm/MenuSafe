package com.menusafe.menusafe.integration;

import com.menusafe.menusafe.TestAdmin;
import com.menusafe.menusafe.model.Allergen;
import com.menusafe.menusafe.model.Category;
import com.menusafe.menusafe.model.DietType;
import com.menusafe.menusafe.model.Meal;
import com.menusafe.menusafe.repository.MealRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

import static com.menusafe.menusafe.model.Allergen.*;
import static com.menusafe.menusafe.model.Category.*;
import static com.menusafe.menusafe.model.DietType.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MealApiIT implements TestAdmin {
    private static final String MEALS = "/api/meals";
    private static final String DETAIL = MEALS + "/{id}";
    private static final String REQUEST = """
            {
              "name": "Mercimek Çorbası",
              "description": "Sıcak çorba",
              "ingredients": "Mercimek, kereviz",
              "price": 89.50,
              "category": "STARTER",
              "allergens": ["CELERY"],
              "allergensKnown": true,
              "dietType": "VEGAN",
              "imageUrl": "/images/meals/mercimek-corbasi.jpg"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MealRepository repository;

    @Autowired
    private EntityManager entityManager;

    private Long insert(String name, String ingredients, Category category, DietType diet,
                        boolean known, Allergen... allergens) {
        Meal meal = new Meal();
        meal.update(name, null, ingredients, BigDecimal.TEN, category, Set.of(allergens), known, diet, null);
        return repository.save(meal).getId();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private Long insertPide() {
        Long id = insert("Pide", "Un, peynir", MAIN_COURSE, VEGETARIAN, true, GLUTEN, MILK);
        flushAndClear();
        return id;
    }

    private void expectNames(RequestBuilder request, String... names) throws Exception {
        mvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder(names)));
    }

    private void expectNotFound(RequestBuilder request) throws Exception {
        mvc.perform(request)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("999999 numaralı yemek bulunamadı."))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    private ResultActions badRequest(RequestBuilder request) throws Exception {
        return mvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.errors").isArray());
    }

    private MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request) {
        return request.with(user(USERNAME).roles("ADMIN")).with(csrf().asHeader());
    }

    private void expectInvalidBody(String body, String message) throws Exception {
        badRequest(asAdmin(post(MEALS)).contentType(APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.message").value("Lütfen girilen bilgileri kontrol edin."))
                .andExpect(jsonPath("$.errors", containsInAnyOrder(message)));
        assertThat(repository.count()).isZero();
    }

    @Test
    void getListsAllMealsIncludingUnknownAllergensWithoutDuplicates() throws Exception {
        insert("Karışım", "Meyve", BEVERAGE, VEGAN, false);
        insertPide();

        expectNames(get(MEALS), "Karışım", "Pide");
    }

    @Test
    void getReturnsMealDetailsAndAllergenNotice() throws Exception {
        Long id = insertPide();

        mvc.perform(get(DETAIL, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.intValue()))
                .andExpect(jsonPath("$.name").value("Pide"))
                .andExpect(jsonPath("$.ingredients").value("Un, peynir"))
                .andExpect(jsonPath("$.category").value("MAIN_COURSE"))
                .andExpect(jsonPath("$.dietType").value("VEGETARIAN"))
                .andExpect(jsonPath("$.allergensKnown").value(true))
                .andExpect(jsonPath("$.allergens", containsInAnyOrder("GLUTEN", "MILK")))
                .andExpect(jsonPath("$.allergenNotice").value(
                        "Örnek veriler gerçek restoran alerjen beyanı değildir. Alerjen güvenliği garanti edilmez."));
    }

    @Test
    void getMissingMealReturnsNotFound() throws Exception {
        expectNotFound(get(DETAIL, 999999));
    }

    @Test
    void postPersistsMealAndReturnsGeneratedId() throws Exception {
        ResultActions result = mvc.perform(asAdmin(post(MEALS)).contentType(APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Mercimek Çorbası"));

        flushAndClear();
        var meals = repository.findAll();
        assertThat(meals).singleElement().satisfies(saved -> {
            assertThat(saved.getName()).isEqualTo("Mercimek Çorbası");
            assertThat(saved.getDescription()).isEqualTo("Sıcak çorba");
            assertThat(saved.getIngredients()).isEqualTo("Mercimek, kereviz");
            assertThat(saved.getPrice()).isEqualByComparingTo("89.50");
            assertThat(saved.getCategory()).isEqualTo(STARTER);
            assertThat(saved.getDietType()).isEqualTo(VEGAN);
            assertThat(saved.getAllergens()).containsExactly(CELERY);
            assertThat(saved.isAllergensKnown()).isTrue();
            assertThat(saved.getImageUrl()).isEqualTo("/images/meals/mercimek-corbasi.jpg");
        });
        result.andExpect(jsonPath("$.id").value(meals.getFirst().getId().intValue()));
    }

    @Test
    void putUpdatesSameRowAndReplacesAllergens() throws Exception {
        Long id = insertPide();

        mvc.perform(asAdmin(put(DETAIL, id)).contentType(APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.intValue()))
                .andExpect(jsonPath("$.allergens", containsInAnyOrder("CELERY")));

        flushAndClear();
        assertThat(repository.count()).isOne();
        Meal updated = repository.findById(id).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Mercimek Çorbası");
        assertThat(updated.getPrice()).isEqualByComparingTo("89.50");
        assertThat(updated.getAllergens()).containsExactly(CELERY);
    }

    @Test
    void deleteRemovesMealAndKeepsOtherRows() throws Exception {
        Long otherId = insert("Su", "Su", BEVERAGE, VEGAN, true);
        Long id = insertPide();

        mvc.perform(asAdmin(delete(DETAIL, id)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        flushAndClear();
        assertThat(repository.existsById(id)).isFalse();
        assertThat(repository.existsById(otherId)).isTrue();
    }

    @Test
    void postRejectsBlankName() throws Exception {
        expectInvalidBody(REQUEST.replace("Mercimek Çorbası", "  "), "Yemek adı zorunludur.");
    }

    @Test
    void postRejectsNegativePrice() throws Exception {
        expectInvalidBody(REQUEST.replace("89.50", "-0.01"), "Fiyat negatif olamaz.");
    }

    @Test
    void postRejectsInvalidDietType() throws Exception {
        badRequest(asAdmin(post(MEALS)).contentType(APPLICATION_JSON).content(REQUEST.replace("VEGAN", "INVALID")))
                .andExpect(jsonPath("$.message").value("İstek biçimi veya alan değeri geçersiz."))
                .andExpect(jsonPath("$.errors").isEmpty());
        assertThat(repository.count()).isZero();
    }

    @Test
    void getRejectsInvalidCategoryParameter() throws Exception {
        badRequest(get(MEALS).param("category", "INVALID"))
                .andExpect(jsonPath("$.message").value("Lütfen girilen bilgileri kontrol edin."))
                .andExpect(jsonPath("$.errors", containsInAnyOrder("category alanının değeri geçersiz.")));
    }

    @Test
    void getRejectsNonNumericId() throws Exception {
        badRequest(get(DETAIL, "abc"))
                .andExpect(jsonPath("$.message").value("İstek biçimi veya alan değeri geçersiz."))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void putMissingMealReturnsNotFoundWithoutInserting() throws Exception {
        expectNotFound(asAdmin(put(DETAIL, 999999)).contentType(APPLICATION_JSON).content(REQUEST));

        assertThat(repository.count()).isZero();
    }

    @Test
    void deleteMissingMealReturnsNotFoundWithoutRemovingOtherRows() throws Exception {
        Long id = insertPide();

        expectNotFound(asAdmin(delete(DETAIL, 999999)));

        assertThat(repository.existsById(id)).isTrue();
    }

    @Nested
    class Filters {
        @BeforeEach
        void prepareMenu() {
            insert("Humus", "Nohut, tahin, limon", STARTER, VEGAN, true, SESAME);
            insert("Yeşil Salata", "Roka, limon", SALAD, VEGAN, true);
            insert("Kereviz Salatası", "Kereviz, elma", SALAD, VEGAN, true, CELERY);
            insert("Peynirli Salata", "Peynir, limon", SALAD, VEGETARIAN, true, MILK);
            insert("Tavuklu Salata", "Tavuk, limon", SALAD, NORMAL, true);
            insert("Özel Salata", "Limon, özel karışım", SALAD, VEGAN, false);
            insert("Smoothie", "Yoğurt, özel karışım", BEVERAGE, VEGETARIAN, false, MILK);
            insertPide();
        }

        @Test
        void searchMatchesPartialNameIgnoringCaseAndSurroundingSpaces() throws Exception {
            expectNames(get(MEALS).param("search", "  YEŞİL SA  "), "Yeşil Salata");
        }

        @Test
        void searchMatchesIngredientWithoutMatchingName() throws Exception {
            expectNames(get(MEALS).param("search", "TAHİN"), "Humus");
        }

        @Test
        void blankSearchAndEmptyExclusionsLeaveResultsUnfiltered() throws Exception {
            expectNames(get(MEALS).param("search", "   ").param("excludeAllergens", ""),
                    "Humus", "Yeşil Salata", "Kereviz Salatası", "Peynirli Salata",
                    "Tavuklu Salata", "Özel Salata", "Smoothie", "Pide");
        }

        @Test
        void categoryLimitsResultsToSalads() throws Exception {
            expectNames(get(MEALS).param("category", "SALAD"),
                    "Yeşil Salata", "Kereviz Salatası", "Peynirli Salata", "Tavuklu Salata", "Özel Salata");
        }

        @Test
        void veganFilterReturnsOnlyVeganMeals() throws Exception {
            expectNames(get(MEALS).param("dietType", "VEGAN"),
                    "Humus", "Yeşil Salata", "Kereviz Salatası", "Özel Salata");
        }

        @Test
        void vegetarianFilterIncludesVeganMealsButNotMeat() throws Exception {
            expectNames(get(MEALS).param("dietType", "VEGETARIAN"),
                    "Humus", "Yeşil Salata", "Kereviz Salatası", "Özel Salata",
                    "Peynirli Salata", "Smoothie", "Pide");
        }

        @Test
        void singleExclusionRejectsMealsEvenWhenTheyHaveOtherAllergens() throws Exception {
            expectNames(get(MEALS).param("excludeAllergens", "MILK"),
                    "Humus", "Yeşil Salata", "Kereviz Salatası", "Tavuklu Salata");
        }

        @Test
        void repeatedParametersExcludeAnyMatchingAllergen() throws Exception {
            expectNames(get(MEALS).param("excludeAllergens", "GLUTEN", "SESAME"),
                    "Yeşil Salata", "Kereviz Salatası", "Peynirli Salata", "Tavuklu Salata");
        }

        @Test
        void exclusionHidesUnknownAndPartiallyDeclaredAllergens() throws Exception {
            expectNames(get(MEALS).param("search", "özel"), "Özel Salata", "Smoothie");

            mvc.perform(get(MEALS).param("search", "özel").param("excludeAllergens", "FISH"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }

        @Test
        void commaSeparatedExclusionsKeepKnownEmptyAllergenSets() throws Exception {
            expectNames(get(MEALS).param("excludeAllergens", "MILK,SESAME,CELERY"),
                    "Yeşil Salata", "Tavuklu Salata");
        }

        @Test
        void searchCategoryDietAndAllergenConditionsMustAllMatch() throws Exception {
            expectNames(get(MEALS).param("search", "limon")
                    .param("category", "SALAD")
                    .param("dietType", "VEGETARIAN")
                    .param("excludeAllergens", "MILK"), "Yeşil Salata");
        }

        @Test
        void unmatchedSearchReturnsEmptyArray() throws Exception {
            mvc.perform(get(MEALS).param("search", "Böğürtlen"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }
    }
}
