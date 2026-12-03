package com.signglove.repository;

import com.signglove.entity.TranslationHistory;
import com.signglove.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TranslationHistoryRepository extends JpaRepository<TranslationHistory, Long> {
    List<TranslationHistory> findByUserOrderByCreatedAtDesc(User user);
    Page<TranslationHistory> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<TranslationHistory> findTop10ByUserOrderByCreatedAtDesc(User user);
    long countByUser(User user);

    @Query("SELECT COUNT(t) FROM TranslationHistory t WHERE t.user = :user AND t.createdAt >= :since")
    long countByUserAndCreatedAtAfter(@Param("user") User user, @Param("since") LocalDateTime since);

    @Query("SELECT t FROM TranslationHistory t WHERE t.user = :user AND LOWER(t.wordOrSentence) LIKE LOWER(CONCAT('%', :query, '%')) ORDER BY t.createdAt DESC")
    List<TranslationHistory> searchByUserAndQuery(@Param("user") User user, @Param("query") String query);
}
