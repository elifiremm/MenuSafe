package com.menusafe.menusafe.repository;

import com.menusafe.menusafe.model.Meal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public interface MealRepository extends JpaRepository<Meal, Long>, JpaSpecificationExecutor<Meal> {
    @Override
    @EntityGraph(attributePaths = "allergens")
    List<Meal> findAll(Specification<Meal> specification);
}
