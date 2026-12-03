package com.signglove.repository;

import com.signglove.entity.Gesture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GestureRepository extends JpaRepository<Gesture, Long> {
    Optional<Gesture> findByGestureCode(String gestureCode);
    List<Gesture> findByActiveTrue();
    List<Gesture> findByCategory(String category);
    long countByActiveTrue();
}
