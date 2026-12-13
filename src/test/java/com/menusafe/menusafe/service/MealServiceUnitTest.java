package com.menusafe.menusafe.service;

import com.menusafe.menusafe.dto.MealFilter;
import com.menusafe.menusafe.dto.MealRequest;
import com.menusafe.menusafe.dto.MealResponse;
import com.menusafe.menusafe.exception.MealNotFoundException;
import com.menusafe.menusafe.model.Allergen;
import com.menusafe.menusafe.model.Category;
import com.menusafe.menusafe.model.DietType;
import com.menusafe.menusafe.model.Meal;
import com.menusafe.menusafe.repository.MealRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class MealServiceUnitTest {
    private static final MealFilter ALL = new MealFilter(null, null, null, null);
    private static final MealRequest HUMMUS = new MealRequest(" Humus ", "Nohut ezmesi", " Nohut, tahin ",
            new BigDecimal("95.50"), Category.STARTER, Set.of(Allergen.SESAME), true,
            DietType.VEGAN, "/images/meals/humus.jpg");

    private final MealRepository repository = mock(MealRepository.class);
    private final MealService service = new MealService(repository);

    private Meal storedMeal(long id) {
        Meal meal = new Meal();
        ReflectionTestUtils.setField(meal, "id", id);
        meal.update("Ayran", null, "Yoğurt, su", BigDecimal.TEN, Category.BEVERAGE,
                Set.of(Allergen.MILK), true, DietType.VEGETARIAN, null);
        return meal;
    }

    @Test
    void findAllReturnsEveryMealInRepositoryOrder() {
        Meal first = storedMeal(8L);
        Meal second = storedMeal(3L);
        HUMMUS.applyTo(second);
        when(repository.findAll(ArgumentMatchers.<Specification<Meal>>notNull())).thenReturn(List.of(first, second));

        List<MealResponse> result = service.findAll(ALL);

        assertThat(result).extracting(MealResponse::id).containsExactly(8L, 3L);
        assertThat(result).extracting(MealResponse::name).containsExactly("Ayran", "Humus");
    }

    @Test
    void findAllReturnsEmptyListWhenNoMealsExist() {
        when(repository.findAll(ArgumentMatchers.<Specification<Meal>>notNull())).thenReturn(List.of());

        List<MealResponse> result = service.findAll(ALL);

        assertThat(result).isEmpty();
    }

    @Test
    void findByIdReturnsRequestedMeal() {
        when(repository.findById(7L)).thenReturn(Optional.of(storedMeal(7L)));

        MealResponse result = service.findById(7L);

        assertThat(result.id()).isEqualTo(7L);
        assertThat(result.name()).isEqualTo("Ayran");
        assertThat(result.allergens()).containsExactly(Allergen.MILK);
    }

    @Test
    void findByIdReportsMissingMealId() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        MealNotFoundException error = assertThrows(MealNotFoundException.class, () -> service.findById(42L));

        assertThat(error).hasMessage("42 numaralı yemek bulunamadı.");
    }

    @Test
    void createSavesTrimmedFieldsAndReturnsGeneratedId() {
        Meal saved = storedMeal(12L);
        HUMMUS.applyTo(saved);
        when(repository.save(any(Meal.class))).thenReturn(saved);
        ArgumentCaptor<Meal> submitted = ArgumentCaptor.forClass(Meal.class);

        MealResponse result = service.create(HUMMUS);

        verify(repository).save(submitted.capture());
        assertThat(submitted.getValue().getId()).isNull();
        assertThat(submitted.getValue()).usingRecursiveComparison().ignoringFields("id").isEqualTo(saved);
        assertThat(submitted.getValue().getName()).isEqualTo("Humus");
        assertThat(submitted.getValue().getIngredients()).isEqualTo("Nohut, tahin");
        assertThat(result.id()).isEqualTo(12L);
    }

    @Test
    void createPropagatesRepositoryFailure() {
        DataIntegrityViolationException failure = new DataIntegrityViolationException("Kayıt başarısız.");
        when(repository.save(any(Meal.class))).thenThrow(failure);

        var error = assertThrows(DataIntegrityViolationException.class, () -> service.create(HUMMUS));

        assertThat(error).isSameAs(failure);
    }

    @Test
    void updateReplacesFieldsAndAllergensOnExistingMeal() {
        Meal existing = storedMeal(4L);
        when(repository.findById(4L)).thenReturn(Optional.of(existing));

        MealResponse result = service.update(4L, HUMMUS);

        assertThat(result).isEqualTo(new MealResponse(4L, "Humus", "Nohut ezmesi", "Nohut, tahin",
                new BigDecimal("95.50"), Category.STARTER, Set.of(Allergen.SESAME), true,
                DietType.VEGAN, "/images/meals/humus.jpg"));
        assertThat(MealResponse.from(existing)).isEqualTo(result);
    }

    @Test
    void updateRejectsMissingMealWithoutCreatingIt() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(MealNotFoundException.class, () -> service.update(42L, HUMMUS));

        verify(repository, never()).save(any());
    }

    @Test
    void deleteRemovesOnlyRequestedMeal() {
        Meal existing = storedMeal(5L);
        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        service.delete(5L);

        verify(repository).findById(5L);
        verify(repository).delete(existing);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void deleteRejectsMissingMealWithoutDeletingAnything() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(MealNotFoundException.class, () -> service.delete(42L));

        verify(repository).findById(42L);
        verifyNoMoreInteractions(repository);
    }
}
