package com.example.server.config;

import com.example.server.entity.Category;
import com.example.server.entity.Scenario;
import com.example.server.entity.enums.CategoryType;
import com.example.server.repository.CategoryRepo;
import com.example.server.repository.ScenarioRepo;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepo categoryRepo;
    private final ScenarioRepo scenarioRepo;

    public DataSeeder(CategoryRepo categoryRepo, ScenarioRepo scenarioRepo) {
        this.categoryRepo = categoryRepo;
        this.scenarioRepo = scenarioRepo;
    }

    @Override
    public void run(String... args) {
        seedCategory("Food", CategoryType.EXPENSE);
        seedCategory("Travel", CategoryType.EXPENSE);
        seedCategory("Accommodation", CategoryType.EXPENSE);
        seedCategory("Entertainment", CategoryType.EXPENSE);
        seedCategory("Risky Spending", CategoryType.EXPENSE);

        if (scenarioRepo.count() == 0) {
            scenarioRepo.save(new Scenario(
                    "Untold Trip: Timișoara → Cluj",
                    "A Romanian student travels to Untold and makes financial decisions.",
                    700
            ));
        }
    }

    private void seedCategory(String name, CategoryType type) {
        categoryRepo.findByName(name).orElseGet(() -> categoryRepo.save(new Category(name, type)));
    }
}
