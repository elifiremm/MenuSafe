package com.menusafe.menusafe.dto;

import com.menusafe.menusafe.model.Allergen;
import com.menusafe.menusafe.model.Category;
import com.menusafe.menusafe.model.DietType;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record MealFilter(String search, Category category, DietType dietType,
                         Set<@NotNull(message = "Alerjen boş olamaz.") Allergen> excludeAllergens) {
}
