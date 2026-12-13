package com.menusafe.menusafe.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "meals")
public class Meal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 2000)
    private String ingredients;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @ElementCollection
    @CollectionTable(name = "meal_allergens", joinColumns = @JoinColumn(name = "meal_id"))
    @Column(name = "allergen", nullable = false)
    @Enumerated(EnumType.STRING)
    private Set<Allergen> allergens = new HashSet<>();

    @Column(nullable = false)
    private boolean allergensKnown;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DietType dietType;

    @Column(length = 2048)
    private String imageUrl;

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getIngredients() { return ingredients; }
    public BigDecimal getPrice() { return price; }
    public Category getCategory() { return category; }
    public Set<Allergen> getAllergens() { return Set.copyOf(allergens); }
    public boolean isAllergensKnown() { return allergensKnown; }
    public DietType getDietType() { return dietType; }
    public String getImageUrl() { return imageUrl; }

    public void update(String name, String description, String ingredients, BigDecimal price,
                       Category category, Set<Allergen> allergens, boolean allergensKnown,
                       DietType dietType, String imageUrl) {
        this.name = name.strip();
        this.description = description;
        this.ingredients = ingredients.strip();
        this.price = price;
        this.category = category;
        this.allergens.clear();
        this.allergens.addAll(allergens);
        this.allergensKnown = allergensKnown;
        this.dietType = dietType;
        this.imageUrl = imageUrl;
    }
}
