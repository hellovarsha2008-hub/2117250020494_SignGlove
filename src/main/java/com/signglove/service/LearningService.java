package com.signglove.service;

import com.signglove.dto.PracticeSubmissionDto;
import com.signglove.entity.Gesture;
import com.signglove.entity.PracticeRecord;
import com.signglove.entity.User;
import com.signglove.repository.GestureRepository;
import com.signglove.repository.PracticeRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LearningService {

    private final GestureRepository gestureRepository;
    private final PracticeRecordRepository practiceRepository;

    public LearningService(GestureRepository gestureRepository,
                           PracticeRecordRepository practiceRepository) {
        this.gestureRepository = gestureRepository;
        this.practiceRepository = practiceRepository;
    }

    public List<Gesture> getLearningCatalogue() {
        return gestureRepository.findByActiveTrue();
    }

    @Transactional
    public PracticeRecord recordPracticeAttempt(User user, PracticeSubmissionDto dto) {
        Gesture gesture = gestureRepository.findByGestureCode(dto.getGestureCode())
                .orElseThrow(() -> new IllegalArgumentException("Unknown gesture code: " + dto.getGestureCode()));

        PracticeRecord record = new PracticeRecord(
                user,
                gesture,
                dto.isSuccessful(),
                dto.getScore(),
                dto.getDurationMs()
        );

        return practiceRepository.save(record);
    }

    public List<PracticeRecord> getUserPracticeHistory(User user) {
        return practiceRepository.findByUserOrderByCreatedAtDesc(user);
    }

    public long getSuccessfulPracticeCount(User user) {
        return practiceRepository.countByUserAndIsSuccessfulTrue(user);
    }

    public double getAveragePracticeScore(User user) {
        Double avg = practiceRepository.getAverageScoreByUser(user);
        return avg != null ? avg : 0.0;
    }
}
