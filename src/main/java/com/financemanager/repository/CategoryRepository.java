package com.financemanager.repository;

import com.financemanager.entity.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Database access for categories. */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** Lists the default categories plus the user's own, defaults first. */
    @Query("select c from Category c where c.user is null or c.user.id = :userId order by c.id")
    List<Category> findAllVisibleTo(Long userId);

    /** Finds a default category or one of the user's own by name, ignoring case. */
    @Query("""
            select c from Category c
            where lower(c.name) = lower(:name) and (c.user is null or c.user.id = :userId)
            """)
    Optional<Category> findVisibleByName(Long userId, String name);

    /** Counts the default categories. */
    long countByUserIsNull();
}
