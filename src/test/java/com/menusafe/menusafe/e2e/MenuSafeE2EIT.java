package com.menusafe.menusafe.e2e;

import com.menusafe.menusafe.TestAdmin;
import com.menusafe.menusafe.model.Allergen;
import com.menusafe.menusafe.model.Category;
import com.menusafe.menusafe.model.DietType;
import com.menusafe.menusafe.model.Meal;
import com.menusafe.menusafe.repository.MealRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static com.menusafe.menusafe.model.Allergen.*;
import static com.menusafe.menusafe.model.Category.*;
import static com.menusafe.menusafe.model.DietType.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1",
        "spring.datasource.url=jdbc:h2:mem:e2e-${random.uuid};DB_CLOSE_DELAY=-1"
})
@Execution(ExecutionMode.SAME_THREAD)
class MenuSafeE2EIT implements TestAdmin {
    private static final String[] MENU = {"Humus", "Pide", "Ayran", "Tavuk", "Salata", "Karışım"};

    @LocalServerPort
    private int port;

    @Autowired
    private MealRepository repository;

    private ChromeDriver driver;
    private long hummusId;

    @RegisterExtension
    final AfterTestExecutionCallback screenshotOnFailure = context -> {
        if (context.getExecutionException().isPresent() && driver != null) {
            try {
                Path directory = Files.createDirectories(Path.of("target", "screenshots"));
                Path file = directory.resolve(context.getRequiredTestMethod().getName() + ".png");
                Files.write(file, driver.getScreenshotAs(OutputType.BYTES));
            } catch (IOException | RuntimeException failure) {
                context.getExecutionException().orElseThrow().addSuppressed(failure);
            }
        }
    };

    @BeforeEach
    void prepareBrowserAndMenu() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1440,1000", "--disable-dev-shm-usage");
        if (Boolean.parseBoolean(System.getProperty("headless", "true"))) {
            options.addArguments("--headless");
        }
        driver = new ChromeDriver(options);

        hummusId = insert("Humus", "Nohut, tahin", STARTER, VEGAN, true, SESAME);
        insert("Pide", "Un, peynir", MAIN_COURSE, VEGETARIAN, true, GLUTEN, MILK);
        insert("Ayran", "Yoğurt, su", BEVERAGE, VEGETARIAN, true, MILK);
        insert("Tavuk", "Tavuk, hardal", MAIN_COURSE, NORMAL, true, MUSTARD);
        insert("Salata", "Domates, roka", SALAD, VEGAN, true);
        insert("Karışım", "Meyve", BEVERAGE, VEGAN, false);
    }

    private long insert(String name, String ingredients, Category category, DietType diet,
                        boolean known, Allergen... allergens) {
        Meal meal = new Meal();
        meal.update(name, name + " açıklaması", ingredients, new BigDecimal("95.50"),
                category, Set.of(allergens), known, diet, null);
        return repository.save(meal).getId();
    }

    @AfterEach
    void closeBrowserAndCleanDatabase() {
        try {
            if (driver != null) driver.quit();
        } finally {
            repository.deleteAll();
        }
    }

    private MenuPage openMenu() {
        driver.get("http://127.0.0.1:" + port + "/");
        return new MenuPage(driver);
    }

    private LoginPage openLogin() {
        driver.get("http://127.0.0.1:" + port + "/admin");
        return new LoginPage(driver);
    }

    private AdminPage openAdmin() {
        openLogin().submit(USERNAME, PASSWORD);
        return new AdminPage(driver);
    }

    @Test
    @DisplayName("E2E-15: Hatalı girişte yönetim paneli kapalı kalır")
    void refusesInvalidLogin() {
        LoginPage login = openLogin();
        login.submit(USERNAME, "wrong");
        assertThat(login.error()).isEqualTo("Kullanıcı adı veya parola hatalı.");
        openLogin();
        assertThat(driver.getCurrentUrl()).endsWith("/login");
    }

    @Test
    @DisplayName("E2E-16: Çıkıştan sonra panel yeniden giriş ister")
    void logoutRequiresFreshLogin() {
        LoginPage login = openAdmin().logout();
        assertThat(login.logoutMessage()).isEqualTo("Güvenli çıkış yaptınız.");
        openLogin();
        assertThat(driver.getCurrentUrl()).endsWith("/login");
    }

    @Test
    @DisplayName("E2E-01 · Ana menü tüm yemek kartlarını yükler")
    void loadsAllMealCards() {
        MenuPage menu = openMenu();

        assertThat(menu.names()).containsExactlyInAnyOrder(MENU);
        assertThat(menu.count()).isEqualTo("6 yemek");
    }

    @Test
    @DisplayName("E2E-02 · Yemek adına göre arama")
    void searchesByMealName() {
        MenuPage menu = openMenu();

        menu.search("humu");

        assertThat(menu.names()).containsExactly("Humus");
    }

    @Test
    @DisplayName("E2E-03 · Kategori filtresi")
    void filtersByCategory() {
        MenuPage menu = openMenu();

        menu.selectCategory("MAIN_COURSE");

        assertThat(menu.names()).containsExactlyInAnyOrder("Pide", "Tavuk");
    }

    @Test
    @DisplayName("E2E-04 · Vejetaryen filtresi vegan yemekleri de gösterir")
    void filtersVeganAndVegetarianMeals() {
        MenuPage menu = openMenu();

        menu.selectDiet("VEGAN");
        assertThat(menu.names()).containsExactlyInAnyOrder("Humus", "Salata", "Karışım");

        menu.selectDiet("VEGETARIAN");
        assertThat(menu.names()).containsExactlyInAnyOrder("Humus", "Salata", "Karışım", "Pide", "Ayran");
    }

    @Test
    @DisplayName("E2E-05 · Süt içeren yemekleri hariç tutma")
    void excludesOneAllergen() {
        MenuPage menu = openMenu();

        menu.exclude("MILK");

        assertThat(menu.names()).containsExactlyInAnyOrder("Humus", "Salata", "Tavuk");
    }

    @Test
    @DisplayName("E2E-06 · Birden fazla alerjeni ve bilinmeyen kayıtları gizleme")
    void excludesMultipleAllergensAndUnknownMeals() {
        MenuPage menu = openMenu();
        assertThat(menu.names()).contains("Karışım");

        menu.exclude("MILK");
        menu.exclude("SESAME");

        assertThat(menu.names()).containsExactlyInAnyOrder("Salata", "Tavuk");
    }

    @Test
    @DisplayName("E2E-07 · Yemek detayını açma ve kapatma")
    void showsDetailsForSelectedMeal() {
        MenuPage menu = openMenu();

        String details = menu.openDetails(hummusId);

        assertThat(details).contains("Humus", "Humus açıklaması", "Nohut, tahin",
                "₺95,50", "Vegan", "Alerjenler: Susam", "Alerjen güvenliği garanti edilmez.");
        menu.closeDetails();
    }

    @Test
    @DisplayName("E2E-08 · Boş sonuç mesajı ve filtreleri temizleme")
    void resetsFiltersAfterEmptySearch() {
        MenuPage menu = openMenu();
        menu.selectCategory("SALAD");
        menu.selectDiet("VEGAN");
        menu.exclude("MILK");
        menu.search("Böğürtlen");
        assertThat(menu.names()).isEmpty();
        assertThat(menu.status()).contains("Sonuç bulunamadı.");

        menu.reset();

        assertThat(menu.filtersAreClear()).isTrue();
        assertThat(menu.names()).containsExactlyInAnyOrder(MENU);
    }

    @Test
    @DisplayName("E2E-09 · Yönetim paneli yemekleri listeler")
    void listsMealsInAdminTable() {
        AdminPage admin = openAdmin();

        assertThat(admin.names()).containsExactlyInAnyOrder(MENU);
    }

    @Test
    @DisplayName("E2E-10 · Yeni yemek ana menüde görünür")
    void createsMealAndShowsItOnMenu() {
        AdminPage admin = openAdmin();
        admin.startAdding();
        admin.fillDrink("Limonata", "45");

        admin.save();

        assertThat(admin.feedback()).isEqualTo("Yemek eklendi.");
        assertThat(admin.names()).hasSize(7).contains("Limonata");
        assertThat(admin.openMenu().names()).hasSize(7).contains("Limonata");
    }

    @Test
    @DisplayName("E2E-11 · Mevcut yemek güncellenir")
    void editsExistingMeal() {
        AdminPage admin = openAdmin();

        admin.rename(hummusId, "Ev Usulü Humus");

        assertThat(admin.feedback()).isEqualTo("Yemek güncellendi.");
        assertThat(admin.names()).hasSize(6).contains("Ev Usulü Humus").doesNotContain("Humus");
        assertThat(repository.findById(hummusId).orElseThrow().getName()).isEqualTo("Ev Usulü Humus");
    }

    @Test
    @DisplayName("E2E-12 · Onaylanan yemek silinir")
    void deletesMealAfterConfirmation() {
        AdminPage admin = openAdmin();
        assertThat(admin.askToDelete(hummusId)).isEqualTo("Humus silinsin mi?");

        admin.confirmDelete();

        assertThat(admin.feedback()).isEqualTo("Yemek silindi.");
        assertThat(admin.names()).hasSize(5).doesNotContain("Humus");
        assertThat(repository.existsById(hummusId)).isFalse();
    }

    @Test
    @DisplayName("E2E-13 · Negatif fiyatla kayıt engellenir")
    void rejectsNegativePrice() {
        AdminPage admin = openAdmin();
        admin.startAdding();
        admin.fillDrink("Limonata", "-1");

        admin.save();

        assertThat(admin.validationError()).contains("Sıfır veya üzerinde");
        assertThat(repository.count()).isEqualTo(MENU.length);
    }

    @Test
    @DisplayName("E2E-14 · Boş zorunlu alanlar bildirilir")
    void rejectsMissingRequiredFields() {
        AdminPage admin = openAdmin();
        admin.startAdding();

        admin.save();

        assertThat(admin.validationError()).isEqualTo(
                "Yemek adı, içindekiler, kategori ve beslenme türü zorunludur.");
        assertThat(repository.count()).isEqualTo(MENU.length);
    }
}
