package com.signglove.repository;

import com.signglove.entity.SensorRecord;
import com.signglove.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SensorRecordRepository extends JpaRepository<SensorRecord, Long> {
    List<SensorRecord> findByDeviceIdOrderByCreatedAtDesc(String deviceId, Pageable pageable);
    List<SensorRecord> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    List<SensorRecord> findByLabeledGesture(String labeledGesture);
}
