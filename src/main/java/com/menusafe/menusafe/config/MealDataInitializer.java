package com.menusafe.menusafe.config;

import com.menusafe.menusafe.dto.MealRequest;
import com.menusafe.menusafe.model.Allergen;
import com.menusafe.menusafe.model.Category;
import com.menusafe.menusafe.model.DietType;
import com.menusafe.menusafe.repository.MealRepository;
import com.menusafe.menusafe.service.MealService;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

import static com.menusafe.menusafe.model.Allergen.*;
import static com.menusafe.menusafe.model.Category.*;
import static com.menusafe.menusafe.model.DietType.*;

@Component
@ConditionalOnProperty(name = "menusafe.seed.enabled", havingValue = "true")
public class MealDataInitializer implements SmartInitializingSingleton {
    private final MealRepository repository;
    private final MealService service;

    public MealDataInitializer(MealRepository repository, MealService service) {
        this.repository = repository;
        this.service = service;
    }

    @Override
    @Transactional
    public void afterSingletonsInstantiated() {
        if (repository.count() > 0) {
            return;
        }

        add("Humus", "Nohut, tahin, limon", 95, STARTER, VEGAN,
                "humus", "Tahinin kadifemsi dokusu ve limonun ferahlığıyla harmanlanmış nohut ezmesi.", true, SESAME);
        add("Haydari", "Yoğurt, nane, sarımsak", 85, STARTER, VEGETARIAN,
                "haydari", "Nanenin ferahlığı ve sarımsağın aromasıyla yoğun kıvamlı yoğurt mezesi.", true, MILK);
        add("Mercimek Çorbası", "Mercimek, soğan, havuç", 90, STARTER, VEGAN,
                "mercimek-corbasi", "Havuç ve soğanın hafif tatlılığıyla dengelenen, ipeksi bir mercimek çorbası.", true);
        add("Karides Güveç", "Karides, tereyağı, domates", 240, STARTER, NORMAL,
                "karides-guvec", "Tereyağında lezzetlenen karidesler, domatesin canlı aromasıyla güveçte buluşuyor.", true, CRUSTACEANS, MILK);

        add("Izgara Somon", "Somon, limon, dereotu", 390, MAIN_COURSE, NORMAL,
                "izgara-somon", "Izgarada kızaran somona taze dereotu ve limon eşlik ediyor.", true, FISH);
        add("Mantı", "Buğday unu, yumurta, kıyma, yoğurt", 260, MAIN_COURSE, NORMAL,
                "manti", "İncecik hamura sarılı kıymalı mantı, serin yoğurtla servis edilir.", true, GLUTEN, EGG, MILK);
        add("Sebzeli Tofu", "Tofu, kabak, havuç", 210, MAIN_COURSE, VEGAN,
                "sebzeli-tofu", "Yumuşak tofu parçaları, kabak ve havucun taze lezzetiyle buluşuyor.", true, SOY);
        add("Peynirli Pide", "Buğday unu, kaşar peyniri", 220, MAIN_COURSE, VEGETARIAN,
                "peynirli-pide", "Kenarları çıtır pide hamurunun üzerinde sıcacık, erimiş kaşar peyniri.", true, GLUTEN, MILK);

        add("Çoban Salata", "Domates, salatalık, soğan", 110, SALAD, VEGAN,
                "coban-salata", "Sulu domates, çıtır salatalık ve ince doğranmış soğanla ferah bir klasik.", true);
        add("Cevizli Salata", "Ceviz, roka, beyaz peynir", 145, SALAD, VEGETARIAN,
                "cevizli-salata", "Rokanın hafif acılığını beyaz peynir ve kıtır ceviz dengeliyor.", true, TREE_NUTS, MILK);
        add("Tavuklu Salata", "Tavuk, marul, hardal", 195, SALAD, NORMAL,
                "tavuklu-salata", "Çıtır marul yaprakları üzerinde tavuk parçaları ve canlı bir hardal dokunuşu.", true, MUSTARD);
        add("Kereviz Salatası", "Kereviz, elma, limon", 125, SALAD, VEGAN,
                "kereviz-salatasi", "Kerevizin kendine özgü aromasına elma ve limonun tazeliği eşlik ediyor.", true, CELERY);

        add("Sütlaç", "Süt, pirinç, şeker", 120, DESSERT, VEGETARIAN,
                "sutlac", "Sütte usulca pişen pirinç taneleriyle yumuşak kıvamlı bir tatlı.", true, MILK);
        add("Meyve Tabağı", "Muz, elma, portakal", 115, DESSERT, VEGAN,
                "meyve-tabagi", "Muz, elma ve portakalla tatlı ve mayhoş bir meyve seçkisi.", true);
        add("Fıstıklı Muz", "Yer fıstığı, muz", 105, DESSERT, VEGAN,
                "fistikli-muz", "Yumuşacık muz dilimleriyle kıtır yer fıstığının tatlı uyumu.", true, PEANUTS);
        add("Cevizli Kek", "Buğday unu, ceviz, yumurta", 130, DESSERT, VEGETARIAN,
                "cevizli-kek", "Her diliminde iri ceviz parçalarıyla yumuşacık bir kek.", true, GLUTEN, TREE_NUTS, EGG);

        add("Ayran", "Yoğurt, su, tuz", 45, BEVERAGE, VEGETARIAN,
                "ayran", "Yoğurdun hafif ekşiliğini bir tutam tuzla dengeleyen serin bir içecek.", true, MILK);
        add("Limonata", "Limon, su, şeker", 65, BEVERAGE, VEGAN,
                "limonata", "Taze limonun ekşiliğiyle şekerin tatlılığını buluşturan ferah bir klasik.", true);
        add("Türk Kahvesi", "Kahve, su", 70, BEVERAGE, VEGAN,
                "turk-kahvesi", "Yoğun kahve aroması ve ince köpüğüyle geleneksel Türk kahvesi.", true);
        add("Günün Smoothie Karışımı", "Meyve, yoğurt, özel karışım", 95, BEVERAGE, VEGETARIAN,
                "smoothie", "Günün meyvelerini yoğurt ve özel karışımla buluşturan kıvamlı bir içecek.", false, MILK);
    }

    private void add(String name, String ingredients, int price, Category category, DietType dietType,
                     String imageName, String description, boolean allergensKnown, Allergen... allergens) {
        service.create(new MealRequest(name, description, ingredients, BigDecimal.valueOf(price),
                category, Set.of(allergens), allergensKnown, dietType, "/images/meals/" + imageName + ".jpg"));
    }
}
