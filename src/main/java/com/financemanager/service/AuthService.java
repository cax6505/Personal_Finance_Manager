package com.financemanager.service;

import com.financemanager.dto.RegisterRequest;
import com.financemanager.dto.RegisterResponse;
import com.financemanager.entity.User;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Handles registration. */
@Service
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Creates an account, or fails with 409 if the email is already registered. */
    public RegisterResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw ApiException.badRequest("Password must be at most 72 bytes long");
        }
        String username = request.username().toLowerCase(Locale.ROOT);
        if (users.existsByUsername(username)) {
            throw ApiException.conflict("Username is already registered");
        }
        User user = users.save(new User(username, passwordEncoder.encode(request.password()),
                request.fullName().trim(), request.phoneNumber()));
        return new RegisterResponse("User registered successfully", user.getId());
    }
}
