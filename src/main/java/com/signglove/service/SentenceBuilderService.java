package com.signglove.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * State manager for live sentence construction.
 * Supports per-user word accumulation, spacing, backspacing, and sentence generation.
 */
@Service
public class SentenceBuilderService {

    private final Map<String, List<String>> userWordBuffers = new ConcurrentHashMap<>();

    /**
     * Appends a recognized word to the user's sentence buffer.
     */
    public synchronized String addWord(String username, String word) {
        if (word == null || word.isBlank() || "UNKNOWN".equalsIgnoreCase(word)) {
            return getCurrentSentence(username);
        }

        List<String> words = userWordBuffers.computeIfAbsent(username, k -> new ArrayList<>());
        words.add(word.trim());
        return getCurrentSentence(username);
    }

    /**
     * Removes the last appended word (backspace).
     */
    public synchronized String removeLastWord(String username) {
        List<String> words = userWordBuffers.get(username);
        if (words != null && !words.isEmpty()) {
            words.remove(words.size() - 1);
        }
        return getCurrentSentence(username);
    }

    /**
     * Clears the current sentence buffer.
     */
    public synchronized void clear(String username) {
        List<String> words = userWordBuffers.get(username);
        if (words != null) {
            words.clear();
        }
    }

    /**
     * Constructs the full sentence from accumulated words with natural punctuation.
     */
    public synchronized String getCurrentSentence(String username) {
        List<String> words = userWordBuffers.get(username);
        if (words == null || words.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            if (i > 0) sb.append(" ");
            sb.append(words.get(i));
        }

        // Capitalize first character and add period if not present
        String text = sb.toString();
        if (!text.isEmpty()) {
            text = Character.toUpperCase(text.charAt(0)) + (text.length() > 1 ? text.substring(1) : "");
        }
        return text;
    }
}
