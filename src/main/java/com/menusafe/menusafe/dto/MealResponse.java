package com.menusafe.menusafe.dto;

import com.menusafe.menusafe.model.*;

import java.math.BigDecimal;
import java.util.Set;

public record MealResponse(Long id, String name, String description, String ingredients,
                           BigDecimal price, Category category, Set<Allergen> allergens,
                           boolean allergensKnown, DietType dietType, String imageUrl) {
    public static MealResponse from(Meal meal) {
        return new MealResponse(meal.getId(), meal.getName(), meal.getDescription(), meal.getIngredients(),
                meal.getPrice(), meal.getCategory(), meal.getAllergens(), meal.isAllergensKnown(),
                meal.getDietType(), meal.getImageUrl());
    }

    public String getAllergenNotice() {
        return "Örnek veriler gerçek restoran alerjen beyanı değildir. Alerjen güvenliği garanti edilmez.";
    }
}
