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
        if (gestureRepository.count() == 0) {
            log.info("Seeding initial 8 SignGlove gestures into database...");
            List<Gesture> defaultGestures = List.of(
                    new Gesture("HELLO", "Hello", "Open palm facing forward with slight wave", "GREETING",
                            0.10, 0.10, 0.10, 0.10, 0.10, 0.05, 0.95, 0.20),
                    new Gesture("HELP", "Help", "Closed fist thumb upright, vertical palm", "EMERGENCY",
                            0.10, 0.90, 0.90, 0.90, 0.90, 0.00, 0.90, 0.35),
                    new Gesture("WATER", "Water", "Three middle fingers straight up (W sign)", "ESSENTIAL",
                            0.85, 0.10, 0.10, 0.10, 0.85, 0.00, 0.98, 0.10),
                    new Gesture("THANK_YOU", "Thank You", "Flat hand moving forward from chin", "POLITE",
                            0.10, 0.10, 0.10, 0.10, 0.10, 0.45, 0.70, -0.40),
                    new Gesture("YES", "Yes", "Closed fist nodding vertically up and down", "COMMON",
                            0.85, 0.85, 0.85, 0.85, 0.85, 0.00, 0.60, 0.75),
                    new Gesture("NO", "No", "Index and middle finger snap down onto thumb", "COMMON",
                            0.20, 0.80, 0.80, 0.10, 0.10, 0.10, 0.90, 0.30),
                    new Gesture("STOP", "Stop", "Open palm extended firmly outward, fingers straight", "COMMAND",
                            0.10, 0.10, 0.10, 0.10, 0.10, 0.00, 0.10, 0.98),
                    new Gesture("GOODBYE", "Goodbye", "Open hand upright with horizontal waving roll", "GREETING",
                            0.15, 0.15, 0.15, 0.15, 0.15, 0.05, 0.85, 0.40)
            );
            gestureRepository.saveAll(defaultGestures);
            log.info("Successfully seeded 8 default gestures.");
        }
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
