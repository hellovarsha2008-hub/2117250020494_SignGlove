package com.signglove.repository;

import com.signglove.entity.PracticeRecord;
import com.signglove.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PracticeRecordRepository extends JpaRepository<PracticeRecord, Long> {
    List<PracticeRecord> findByUserOrderByCreatedAtDesc(User user);
    long countByUserAndIsSuccessfulTrue(User user);
    long countByUser(User user);

    @Query("SELECT AVG(p.score) FROM PracticeRecord p WHERE p.user = :user")
    Double getAverageScoreByUser(@Param("user") User user);
}
