package com.menusafe.menusafe.service;

import com.menusafe.menusafe.dto.MealFilter;
import com.menusafe.menusafe.dto.MealRequest;
import com.menusafe.menusafe.dto.MealResponse;
import com.menusafe.menusafe.exception.MealNotFoundException;
import com.menusafe.menusafe.model.Meal;
import com.menusafe.menusafe.repository.MealRepository;
import com.menusafe.menusafe.repository.MealSpecifications;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MealService {
    private final MealRepository repository;

    public MealService(MealRepository repository) {
        this.repository = repository;
    }

    public List<MealResponse> findAll(MealFilter filter) {
        return repository.findAll(MealSpecifications.matching(filter)).stream()
                .map(MealResponse::from).toList();
    }

    public MealResponse findById(Long id) {
        return MealResponse.from(requireMeal(id));
    }

    @Transactional
    public MealResponse create(MealRequest request) {
        Meal meal = new Meal();
        request.applyTo(meal);
        return MealResponse.from(repository.save(meal));
    }

    @Transactional
    public MealResponse update(Long id, MealRequest request) {
        Meal meal = requireMeal(id);
        request.applyTo(meal);
        return MealResponse.from(meal);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(requireMeal(id));
    }

    private Meal requireMeal(Long id) {
        return repository.findById(id).orElseThrow(() -> new MealNotFoundException(id));
    }
}
