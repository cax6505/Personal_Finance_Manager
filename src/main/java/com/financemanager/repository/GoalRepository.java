package com.financemanager.repository;

import com.financemanager.entity.Goal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for savings goals. */
public interface GoalRepository extends JpaRepository<Goal, Long> {

    /** Lists a user's goals in the order they were created. */
    List<Goal> findByUserIdOrderById(Long userId);
}
