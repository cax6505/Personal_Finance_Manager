package com.financemanager.repository;

import com.financemanager.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for users. */
public interface UserRepository extends JpaRepository<User, Long> {

    /** Finds a user by their (lower case) email. */
    Optional<User> findByUsername(String username);

    /** Checks whether an email is already registered. */
    boolean existsByUsername(String username);
}
