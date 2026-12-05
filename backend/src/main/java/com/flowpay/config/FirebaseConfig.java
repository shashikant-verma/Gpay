package com.flowpay.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${firebase.config.path:}")
    private String firebaseConfigPath;

    @Value("${firebase.messaging.enabled:true}")
    private boolean messagingEnabled;

    @Bean
    public FirebaseMessaging firebaseMessaging() {
        if (!messagingEnabled) {
            log.info("Firebase Cloud Messaging is disabled via configuration.");
            return null;
        }

        if (!StringUtils.hasText(firebaseConfigPath)) {
            log.warn("FIREBASE_CONFIG_PATH is not set; FCM notifications will be skipped.");
            return null;
        }

        Path path = Path.of(firebaseConfigPath);
        if (!Files.exists(path)) {
            log.warn("Firebase service account file not found at '{}'; FCM notifications will be skipped.", firebaseConfigPath);
            return null;
        }

        try (InputStream serviceAccount = new FileInputStream(path.toFile())) {
            FirebaseApp app;
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                        .build();
                app = FirebaseApp.initializeApp(options);
                log.info("FirebaseApp initialized successfully.");
            } else {
                app = FirebaseApp.getInstance();
            }
            return FirebaseMessaging.getInstance(app);
        } catch (IOException ex) {
            log.error("Failed to initialize Firebase Admin SDK from '{}': {}", firebaseConfigPath, ex.getMessage());
            return null;
        }
    }
}
