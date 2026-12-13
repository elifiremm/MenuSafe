package com.menusafe.menusafe.exception;

public class MealNotFoundException extends RuntimeException {
    public MealNotFoundException(Long id) {
        super(id + " numaralı yemek bulunamadı.");
    }
}
