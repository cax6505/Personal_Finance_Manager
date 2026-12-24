package com.financemanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financemanager.dto.CategoryRequest;
import com.financemanager.dto.CategoryResponse;
import com.financemanager.entity.Category;
import com.financemanager.entity.CategoryType;
import com.financemanager.entity.User;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.CategoryRepository;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categories;
    @Mock
    private TransactionRepository transactions;
    @Mock
    private UserRepository users;
    @InjectMocks
    private CategoryService service;

    private final Category food = new Category("Food", CategoryType.EXPENSE, null);
    private final Category gym = new Category("Gym", CategoryType.EXPENSE, mock(User.class));

    @Test
    void listMarksCustomCategories() {
        when(categories.findAllVisibleTo(1L)).thenReturn(List.of(food, gym));

        assertThat(service.list(1L).categories()).extracting(CategoryResponse::isCustom).containsExactly(false, true);
    }

    @Test
    void createTrimsNameAndSaves() {
        when(users.getReferenceById(1L)).thenReturn(mock(User.class));
        when(categories.save(any())).thenAnswer(call -> call.getArgument(0));

        CategoryResponse created = service.create(1L, new CategoryRequest(" Freelance ", CategoryType.INCOME));

        assertThat(created.name()).isEqualTo("Freelance");
        assertThat(created.isCustom()).isTrue();
    }

    @Test
    void createRejectsExistingName() {
        when(categories.findVisibleByName(1L, "Food")).thenReturn(Optional.of(food));

        assertStatus(HttpStatus.CONFLICT, () -> service.create(1L, new CategoryRequest("Food", CategoryType.EXPENSE)));
    }

    @Test
    void deleteRemovesUnusedCustomCategory() {
        when(categories.findVisibleByName(1L, "Gym")).thenReturn(Optional.of(gym));

        service.delete(1L, "Gym");

        verify(categories).delete(gym);
    }

    @Test
    void deleteRejectsUnknownDefaultAndUsedCategories() {
        when(categories.findVisibleByName(1L, "Nope")).thenReturn(Optional.empty());
        when(categories.findVisibleByName(1L, "Food")).thenReturn(Optional.of(food));
        when(categories.findVisibleByName(1L, "Gym")).thenReturn(Optional.of(gym));
        when(transactions.existsByCategoryId(gym.getId())).thenReturn(true);

        assertStatus(HttpStatus.NOT_FOUND, () -> service.delete(1L, "Nope"));
        assertStatus(HttpStatus.FORBIDDEN, () -> service.delete(1L, "Food"));
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.delete(1L, "Gym"));
        verify(categories, never()).delete(any());
    }

    private static void assertStatus(HttpStatus status, Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
                ex -> assertThat(ex.getStatus()).isEqualTo(status));
    }
}
