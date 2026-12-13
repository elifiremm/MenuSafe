package com.menusafe.menusafe.dto;

import com.menusafe.menusafe.model.Allergen;
import com.menusafe.menusafe.model.Category;
import com.menusafe.menusafe.model.DietType;
import com.menusafe.menusafe.model.Meal;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MealResponseUnitTest {
    @Test
    void fromPreservesAllFieldsAndWarnsAboutIncompleteAllergenData() {
        Meal meal = new Meal();
        ReflectionTestUtils.setField(meal, "id", 20L);
        meal.update("Smoothie", "Günün karışımı", "Yoğurt, meyve", new BigDecimal("59.90"),
                Category.BEVERAGE, Set.of(Allergen.MILK), false, DietType.VEGETARIAN, "/smoothie.jpg");

        MealResponse response = MealResponse.from(meal);

        assertThat(response).isEqualTo(new MealResponse(20L, "Smoothie", "Günün karışımı",
                "Yoğurt, meyve", new BigDecimal("59.90"), Category.BEVERAGE, Set.of(Allergen.MILK),
                false, DietType.VEGETARIAN, "/smoothie.jpg"));
        assertThat(response.getAllergenNotice()).contains("Alerjen güvenliği garanti edilmez.");
    }

    @Test
    void responseRetainsOriginalAllergensAfterEntityUpdate() {
        Meal meal = new Meal();
        meal.update("Kek", null, "Un, yumurta", BigDecimal.TEN, Category.DESSERT,
                Set.of(Allergen.GLUTEN, Allergen.EGG), true, DietType.VEGETARIAN, null);
        MealResponse response = MealResponse.from(meal);

        meal.update("Meyve", null, "Elma", BigDecimal.ONE, Category.DESSERT,
                Set.of(), true, DietType.VEGAN, null);

        assertThat(meal.getAllergens()).isEmpty();
        assertThat(response.allergens()).containsExactlyInAnyOrder(Allergen.GLUTEN, Allergen.EGG);
    }
}
