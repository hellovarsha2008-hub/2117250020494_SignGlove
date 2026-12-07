package com.signglove.service;

import com.signglove.entity.Gesture;
import com.signglove.repository.GestureRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class GestureService {

    private static final Logger log = LoggerFactory.getLogger(GestureService.class);

    private final GestureRepository gestureRepository;

    public GestureService(GestureRepository gestureRepository) {
        this.gestureRepository = gestureRepository;
    }

    @PostConstruct
    @Transactional
    public void seedInitialGesturesIfEmpty() {
        List<String> easyThree = List.of("HELLO", "YES", "HELP");

        // Deactivate any old/extra words in the database so only the 3 easy words appear
        gestureRepository.findAll().forEach(g -> {
            boolean shouldBeActive = easyThree.contains(g.getGestureCode());
            if (g.isActive() != shouldBeActive) {
                g.setActive(shouldBeActive);
                gestureRepository.save(g);
            }
        });

        // Ensure the 3 easy flex-sensor + MPU6050 words exist
        if (gestureRepository.findByGestureCode("HELLO").isEmpty()) {
            gestureRepository.save(new Gesture("HELLO", "Hello", "Open hand, all fingers straight", "GREETING",
                    0.10, 0.10, 0.10, 0.10, 0.10, 0.05, 0.95, 0.20));
        }
        if (gestureRepository.findByGestureCode("YES").isEmpty()) {
            gestureRepository.save(new Gesture("YES", "Yes", "Closed fist, all fingers bent", "COMMON",
                    0.85, 0.85, 0.85, 0.85, 0.85, 0.00, 0.60, 0.75));
        }
        if (gestureRepository.findByGestureCode("HELP").isEmpty()) {
            gestureRepository.save(new Gesture("HELP", "Help", "Thumbs up (or open hand tilted)", "EMERGENCY",
                    0.10, 0.90, 0.90, 0.90, 0.90, 0.00, 0.90, 0.35));
        }
        log.info("Synced SignGlove vocabulary to 3 easy gestures: HELLO, YES, HELP.");
    }

    public List<Gesture> getAllActiveGestures() {
        return gestureRepository.findByActiveTrue();
    }

    public List<Gesture> getAllGestures() {
        return gestureRepository.findAll();
    }

    public Optional<Gesture> findByCode(String code) {
        return gestureRepository.findByGestureCode(code);
    }

    @Transactional
    public Gesture saveGesture(Gesture gesture) {
        return gestureRepository.save(gesture);
    }

    @Transactional
    public void toggleGestureStatus(Long id) {
        gestureRepository.findById(id).ifPresent(g -> {
            g.setActive(!g.isActive());
            gestureRepository.save(g);
        });
    }

    @Transactional
    public void deleteGesture(Long id) {
        gestureRepository.deleteById(id);
    }
}
