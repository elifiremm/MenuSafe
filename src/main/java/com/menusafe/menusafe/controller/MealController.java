package com.menusafe.menusafe.controller;

import com.menusafe.menusafe.dto.MealFilter;
import com.menusafe.menusafe.dto.MealRequest;
import com.menusafe.menusafe.dto.MealResponse;
import com.menusafe.menusafe.service.MealService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/meals")
public class MealController {
    private final MealService service;

    public MealController(MealService service) {
        this.service = service;
    }

    @GetMapping
    public List<MealResponse> findAll(@Valid @ModelAttribute MealFilter filter) {
        return service.findAll(filter);
    }

    @GetMapping("/{id}")
    public MealResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealResponse create(@Valid @RequestBody MealRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public MealResponse update(@PathVariable Long id, @Valid @RequestBody MealRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
