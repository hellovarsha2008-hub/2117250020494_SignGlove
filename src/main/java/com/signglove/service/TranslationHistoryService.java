package com.signglove.service;

import com.signglove.entity.TranslationHistory;
import com.signglove.entity.User;
import com.signglove.repository.TranslationHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TranslationHistoryService {

    private final TranslationHistoryRepository historyRepository;

    public TranslationHistoryService(TranslationHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Transactional
    public TranslationHistory recordTranslation(User user, String text, String type,
                                               Double confidence, String source, String mode) {
        TranslationHistory record = new TranslationHistory(
                user,
                text,
                type != null ? type : "WORD",
                confidence != null ? confidence : 0.85,
                source != null ? source : "SIMULATED",
                mode != null ? mode : "SOFTWARE"
        );
        return historyRepository.save(record);
    }

    public List<TranslationHistory> getRecentTranslations(User user, int limit) {
        Page<TranslationHistory> page = historyRepository.findByUserOrderByCreatedAtDesc(user, PageRequest.of(0, limit));
        return page.getContent();
    }

    public List<TranslationHistory> searchTranslations(User user, String query) {
        if (query == null || query.isBlank()) {
            return historyRepository.findByUserOrderByCreatedAtDesc(user);
        }
        return historyRepository.searchByUserAndQuery(user, query.trim());
    }

    public long getTotalTranslationsCount(User user) {
        return historyRepository.countByUser(user);
    }

    public long getTodayTranslationsCount(User user) {
        LocalDateTime startOfToday = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        return historyRepository.countByUserAndCreatedAtAfter(user, startOfToday);
    }

    @Transactional
    public void deleteTranslation(Long id) {
        historyRepository.deleteById(id);
    }
}
