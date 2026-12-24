package com.financemanager.config;

import com.financemanager.entity.Category;
import com.financemanager.entity.CategoryType;
import com.financemanager.repository.CategoryRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** General application beans. */
@Configuration
public class AppConfig {

    /** The clock that decides what "today" is. UTC, so results do not depend on the server's location. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** Adds the default categories the first time the application starts. */
    @Bean
    public CommandLineRunner seedDefaultCategories(CategoryRepository categories) {
        return args -> {
            if (categories.countByUserIsNull() == 0) {
                categories.saveAll(List.of(
                        new Category("Salary", CategoryType.INCOME, null),
                        new Category("Food", CategoryType.EXPENSE, null),
                        new Category("Rent", CategoryType.EXPENSE, null),
                        new Category("Transportation", CategoryType.EXPENSE, null),
                        new Category("Entertainment", CategoryType.EXPENSE, null),
                        new Category("Healthcare", CategoryType.EXPENSE, null),
                        new Category("Utilities", CategoryType.EXPENSE, null)));
            }
        };
    }
}
