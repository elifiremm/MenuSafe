package com.menusafe.menusafe.dto;

import com.menusafe.menusafe.model.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;

public record MealRequest(
        @NotBlank(message = "Yemek adı zorunludur.")
        @Size(max = 255, message = "Yemek adı en fazla 255 karakter olabilir.") String name,
        @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.") String description,
        @NotBlank(message = "İçerik zorunludur.")
        @Size(max = 2000, message = "İçerik en fazla 2000 karakter olabilir.") String ingredients,
        @NotNull(message = "Fiyat zorunludur.")
        @PositiveOrZero(message = "Fiyat negatif olamaz.")
        @Digits(integer = 10, fraction = 2, message = "Fiyat en fazla 10 tam ve 2 kesir basamağı içerebilir.")
        BigDecimal price,
        @NotNull(message = "Kategori zorunludur.") Category category,
        @NotNull(message = "Alerjen listesi zorunludur. Boş liste için [] gönderin.")
        Set<@NotNull(message = "Alerjen boş olamaz.") Allergen> allergens,
        @NotNull(message = "Alerjen bilgisinin bilinirliği zorunludur.") Boolean allergensKnown,
        @NotNull(message = "Beslenme türü zorunludur.") DietType dietType,
        @Size(max = 2048, message = "Görsel adresi en fazla 2048 karakter olabilir.") String imageUrl
) {
    public void applyTo(Meal meal) {
        meal.update(name, description, ingredients, price, category, allergens, allergensKnown, dietType, imageUrl);
    }
}
