package com.financemanager.repository;

import com.financemanager.dto.CategoryTotal;
import com.financemanager.entity.CategoryType;
import com.financemanager.entity.Transaction;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Database access for transactions. */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /** Lists a user's transactions, newest first. Any filter may be null. */
    @Query("""
            select t from Transaction t join fetch t.category c
            where t.user.id = :userId
              and (:startDate is null or t.date >= :startDate)
              and (:endDate is null or t.date <= :endDate)
              and (:categoryId is null or c.id = :categoryId)
              and (:category is null or lower(c.name) = lower(:category))
              and (:type is null or c.type = :type)
            order by t.date desc, t.id desc
            """)
    List<Transaction> search(Long userId, LocalDate startDate, LocalDate endDate,
                             Long categoryId, String category, CategoryType type);

    /** Adds up a user's transactions per category between two dates, inclusive. */
    @Query("""
            select new com.financemanager.dto.CategoryTotal(c.name, c.type, sum(t.amount))
            from Transaction t join t.category c
            where t.user.id = :userId and t.date between :from and :to
            group by c.name, c.type
            order by c.name
            """)
    List<CategoryTotal> sumByCategory(Long userId, LocalDate from, LocalDate to);

    /** Checks whether any transaction uses a category. */
    boolean existsByCategoryId(Long categoryId);
}
