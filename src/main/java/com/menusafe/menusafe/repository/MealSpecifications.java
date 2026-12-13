package com.menusafe.menusafe.repository;

import com.menusafe.menusafe.dto.MealFilter;
import com.menusafe.menusafe.model.Allergen;
import com.menusafe.menusafe.model.DietType;
import com.menusafe.menusafe.model.Meal;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class MealSpecifications {
    private MealSpecifications() {
    }

    public static Specification<Meal> matching(MealFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.search() != null && !filter.search().isBlank()) {
                Expression<String> term = normalize(builder, builder.literal(filter.search().strip()));
                predicates.add(builder.or(
                        builder.gt(builder.locate(normalize(builder, root.get("name")), term), 0),
                        builder.gt(builder.locate(normalize(builder, root.get("ingredients")), term), 0)));
            }
            if (filter.category() != null) {
                predicates.add(builder.equal(root.get("category"), filter.category()));
            }
            if (filter.dietType() == DietType.VEGETARIAN) {
                predicates.add(root.get("dietType").in(DietType.VEGETARIAN, DietType.VEGAN));
            } else if (filter.dietType() != null) {
                predicates.add(builder.equal(root.get("dietType"), filter.dietType()));
            }
            if (filter.excludeAllergens() != null && !filter.excludeAllergens().isEmpty()) {
                predicates.add(builder.isTrue(root.get("allergensKnown")));
                for (Allergen allergen : filter.excludeAllergens()) {
                    predicates.add(builder.isNotMember(allergen, root.get("allergens")));
                }
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Expression<String> normalize(CriteriaBuilder builder, Expression<String> value) {
        return builder.lower(builder.replace(builder.replace(value, "İ", "i"), "ı", "i"));
    }
}
