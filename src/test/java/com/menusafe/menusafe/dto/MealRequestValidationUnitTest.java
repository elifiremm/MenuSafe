package com.menusafe.menusafe.dto;

import com.menusafe.menusafe.model.Category;
import com.menusafe.menusafe.model.DietType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MealRequestValidationUnitTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private MealRequest drink(String price) {
        return new MealRequest("Su", null, "Su", new BigDecimal(price), Category.BEVERAGE,
                Set.of(), false, DietType.VEGAN, null);
    }

    @Test
    void rejectsBlankNameAndIngredients() {
        MealRequest request = new MealRequest("  \t", null, "", BigDecimal.ONE, Category.STARTER,
                Set.of(), true, DietType.VEGAN, null);

        var errors = validator.validate(request);

        assertThat(errors).extracting(ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder("Yemek adı zorunludur.", "İçerik zorunludur.");
    }

    @Test
    void reportsEveryMissingRequiredField() {
        MealRequest request = new MealRequest(null, null, null, null, null, null, null, null, null);

        var errors = validator.validate(request);

        assertThat(errors).extracting(error -> error.getPropertyPath().toString())
                .containsExactlyInAnyOrder("name", "ingredients", "price", "category",
                        "allergens", "allergensKnown", "dietType");
    }

    @Test
    void rejectsNullAllergenInsideSet() {
        MealRequest request = new MealRequest("Su", null, "Su", BigDecimal.ONE, Category.BEVERAGE,
                Collections.singleton(null), false, DietType.VEGAN, null);

        var errors = validator.validate(request);

        assertThat(errors).extracting(ConstraintViolation::getMessage).containsExactly("Alerjen boş olamaz.");
    }

    @Test
    void rejectsNegativePrice() {
        MealRequest request = drink("-0.01");

        var errors = validator.validate(request);

        assertThat(errors).extracting(ConstraintViolation::getMessage).containsExactly("Fiyat negatif olamaz.");
    }

    @Test
    void acceptsZeroPriceAndUnknownAllergens() {
        MealRequest request = drink("0.00");

        var errors = validator.validate(request);

        assertThat(errors).isEmpty();
    }

    @Test
    void rejectsMoreThanTwoFractionDigits() {
        MealRequest request = drink("1.001");

        var errors = validator.validate(request);

        assertThat(errors).extracting(error -> error.getPropertyPath().toString()).containsExactly("price");
    }

    @Test
    void acceptsMaximumPriceAndTextLengths() {
        MealRequest request = new MealRequest("A".repeat(255), "B".repeat(1000), "C".repeat(2000),
                new BigDecimal("9999999999.99"), Category.STARTER, Set.of(), true,
                DietType.VEGAN, "D".repeat(2048));

        var errors = validator.validate(request);

        assertThat(errors).isEmpty();
    }

    @Test
    void rejectsValuesJustBeyondStorageLimits() {
        MealRequest request = new MealRequest("A".repeat(256), "B".repeat(1001), "C".repeat(2001),
                new BigDecimal("10000000000.00"), Category.STARTER, Set.of(), true,
                DietType.VEGAN, "D".repeat(2049));

        var errors = validator.validate(request);

        assertThat(errors).extracting(error -> error.getPropertyPath().toString())
                .containsExactlyInAnyOrder("name", "description", "ingredients", "price", "imageUrl");
    }
}
