package com.financemanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financemanager.dto.RegisterRequest;
import com.financemanager.entity.User;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private PasswordEncoder encoder;
    @InjectMocks
    private AuthService service;

    @Test
    void registerStoresLowerCaseUsernameAndHashedPassword() {
        when(encoder.encode("password123")).thenReturn("hash");
        when(users.save(any())).thenAnswer(call -> call.getArgument(0));

        service.register(new RegisterRequest("John@Example.com", "password123", " John Doe ", "+1234567890"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("john@example.com");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hash");
        assertThat(saved.getValue().getFullName()).isEqualTo("John Doe");
        assertThat(saved.getValue().getPhoneNumber()).isEqualTo("+1234567890");
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(users.existsByUsername("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                new RegisterRequest("john@example.com", "password123", "John", "+1234567890")))
                .isInstanceOf(ApiException.class).hasMessage("Username is already registered");
        verify(users, never()).save(any());
    }

    @Test
    void registerRejectsPasswordLongerThanBcryptSupports() {
        assertThatThrownBy(() -> service.register(
                new RegisterRequest("john@example.com", "é".repeat(40), "John", "+1234567890")))
                .isInstanceOf(ApiException.class).hasMessageContaining("72 bytes");
    }
}
