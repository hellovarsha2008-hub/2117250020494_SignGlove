package com.signglove;

import com.signglove.entity.User;
import com.signglove.entity.UserSettings;
import com.signglove.repository.UserRepository;
import com.signglove.repository.UserSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.sql.DataSource;
import java.sql.Connection;

@SpringBootApplication
@EnableScheduling
public class SignGloveApplication {

    private static final Logger log = LoggerFactory.getLogger(SignGloveApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(SignGloveApplication.class, args);
    }

    /**
     * Diagnostic startup hook to verify database connectivity and seed default accounts if empty.
     */
    @Bean
    public CommandLineRunner databaseVerificationRunner(
            DataSource dataSource,
            UserRepository userRepository,
            UserSettingsRepository settingsRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            log.info("==================================================================");
            log.info("🚀 SignGlove Edge AI Platform Initializing...");
            try (Connection conn = dataSource.getConnection()) {
                log.info("✅ Database connection successful!");
                log.info("   Database Product: {} {}", conn.getMetaData().getDatabaseProductName(), conn.getMetaData().getDatabaseProductVersion());
                log.info("   Catalog / Schema: {}", conn.getCatalog());
            } catch (Exception e) {
                log.error("❌ Failed to establish database connection: {}", e.getMessage());
                log.warn("⚠️ Please ensure MySQL is running on localhost:3306 or adjust application.properties.");
            }

            // Seed default admin and user accounts if database is empty
            if (userRepository.count() == 0) {
                log.info("🌱 Seeding default initial users...");

                User admin = new User("admin", "admin@signglove.com", passwordEncoder.encode("admin123"), "System Administrator");
                admin.setRole("ROLE_ADMIN");
                userRepository.save(admin);
                settingsRepository.save(new UserSettings(admin));

                User demoUser = new User("user", "user@signglove.com", passwordEncoder.encode("user123"), "Alex Rivera");
                demoUser.setRole("ROLE_USER");
                userRepository.save(demoUser);
                settingsRepository.save(new UserSettings(demoUser));

                log.info("✅ Default users created:");
                log.info("   Admin: username='admin', password='admin123'");
                log.info("   User:  username='user',  password='user123'");
            }

            log.info("🌐 SignGlove Web Application is ready on http://localhost:8080");
            log.info("==================================================================");
        };
    }
}
