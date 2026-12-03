package com.signglove.service;

import com.signglove.dto.UserProfileDto;
import com.signglove.dto.UserRegistrationDto;
import com.signglove.entity.User;
import com.signglove.entity.UserSettings;
import com.signglove.repository.UserRepository;
import com.signglove.repository.UserSettingsRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserSettingsRepository settingsRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       UserSettingsRepository settingsRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.settingsRepository = settingsRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerUser(UserRegistrationDto dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new IllegalArgumentException("Username '" + dto.getUsername() + "' is already taken.");
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email '" + dto.getEmail() + "' is already registered.");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }

        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setFullName(dto.getFullName().trim());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole("ROLE_USER");
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        // Initialize default user settings
        UserSettings settings = new UserSettings(savedUser);
        settingsRepository.save(settings);
        savedUser.setSettings(settings);

        return savedUser;
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional
    public void updateProfileAndSettings(String username, UserProfileDto dto) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        if (dto.getFullName() != null && !dto.getFullName().isBlank()) {
            user.setFullName(dto.getFullName().trim());
        }
        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            user.setEmail(dto.getEmail().trim().toLowerCase());
        }
        userRepository.save(user);

        UserSettings settings = settingsRepository.findByUser(user)
                .orElseGet(() -> new UserSettings(user));

        if (dto.getLanguage() != null) settings.setLanguage(dto.getLanguage());
        if (dto.getSpeechVoice() != null) settings.setSpeechVoice(dto.getSpeechVoice());
        if (dto.getSpeechPitch() != null) settings.setSpeechPitch(dto.getSpeechPitch());
        if (dto.getSpeechRate() != null) settings.setSpeechRate(dto.getSpeechRate());
        if (dto.getRecognitionMode() != null) settings.setRecognitionMode(dto.getRecognitionMode());
        if (dto.getConfidenceThreshold() != null) settings.setConfidenceThreshold(dto.getConfidenceThreshold());
        if (dto.getDeviceId() != null) settings.setDeviceId(dto.getDeviceId());
        if (dto.getDeviceIp() != null) settings.setDeviceIp(dto.getDeviceIp());
        if (dto.getDevicePort() != null) settings.setDevicePort(dto.getDevicePort());
        settings.setRecordDebugSensorData(dto.isRecordDebugSensorData());

        settingsRepository.save(settings);
    }
}
