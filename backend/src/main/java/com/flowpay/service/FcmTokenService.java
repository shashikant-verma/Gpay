package com.flowpay.service;

import com.flowpay.entity.User;
import com.flowpay.exception.UserNotFoundException;
import com.flowpay.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class FcmTokenService {

    private static final Logger log = LoggerFactory.getLogger(FcmTokenService.class);

    private final UserRepository userRepository;

    public FcmTokenService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public void storeFcmToken(Long userId, String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("USER_NOT_FOUND", "User not found."));
        user.setFcmToken(token.trim());
        userRepository.save(user);
        log.info("[FCM] Stored device token for userId={} handle={}", userId, user.getHandle());
    }

    @Transactional(readOnly = true)
    public String getFcmToken(Long userId) {
        return userRepository.findById(userId)
                .map(User::getFcmToken)
                .filter(StringUtils::hasText)
                .orElse(null);
    }

    @Transactional
    public void registerDeviceToken(Long userId, String token) {
        storeFcmToken(userId, token);
    }

    @Transactional
    public void clearFcmToken(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            if (user.getFcmToken() != null) {
                user.setFcmToken(null);
                userRepository.save(user);
                log.warn("[FCM] Cleared invalid/unregistered FCM token for userId={} handle={}", userId, user.getHandle());
            }
        });
    }
}
