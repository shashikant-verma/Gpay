package com.flowpay.service;

import com.flowpay.dto.AuthUserResponse;
import com.flowpay.dto.BalanceResponse;
import com.flowpay.dto.SigninRequest;
import com.flowpay.dto.SignupRequest;
import com.flowpay.dto.UserSummaryResponse;
import com.flowpay.entity.User;
import com.flowpay.exception.AccountInactiveException;
import com.flowpay.exception.InvalidCredentialsException;
import com.flowpay.exception.PhoneAlreadyRegisteredException;
import com.flowpay.exception.UserNotFoundException;
import com.flowpay.repository.UserRepository;
import com.flowpay.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;

@Service
public class UserService {

    private static final String HANDLE_DOMAIN = "@flowpay";
    private static final BigDecimal INITIAL_SANDBOX_BALANCE = new BigDecimal("10000.00");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final FcmTokenService fcmTokenService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            FcmTokenService fcmTokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.fcmTokenService = fcmTokenService;
    }

    @Transactional
    public AuthUserResponse signup(SignupRequest request) {
        String normalizedPhone = request.phoneNumber().trim();
        if (userRepository.existsByPhoneNumber(normalizedPhone)) {
            throw new PhoneAlreadyRegisteredException(
                    "This phone number is already registered. Please sign in instead."
            );
        }

        String handle = generateUniqueHandle(request.name());
        User user = new User();
        user.setName(request.name().trim());
        user.setPhoneNumber(normalizedPhone);
        user.setHandle(handle);
        user.setPinHash(passwordEncoder.encode(request.pin()));
        user.setBalance(INITIAL_SANDBOX_BALANCE);
        user.setIsActive(Boolean.TRUE);

        User saved = userRepository.save(user);
        String token = jwtTokenProvider.generateToken(saved.getId(), saved.getHandle());

        return new AuthUserResponse(
                saved.getId(),
                saved.getHandle(),
                saved.getName(),
                MoneyFormatter.format(saved.getBalance()),
                token,
                saved.getCreatedAt(),
                null
        );
    }

    @Transactional
    public AuthUserResponse signin(SigninRequest request) {
        User user = userRepository.findByPhoneNumber(request.phoneNumber().trim())
                .orElseThrow(() -> new UserNotFoundException(
                        "USER_NOT_FOUND",
                        "No account found for the provided phone number."
                ));

        if (!passwordEncoder.matches(request.pin(), user.getPinHash())) {
            throw new InvalidCredentialsException("Phone number or PIN is incorrect.");
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new AccountInactiveException("This account is inactive.");
        }

        if (StringUtils.hasText(request.fcmToken())) {
            fcmTokenService.registerDeviceToken(user.getId(), request.fcmToken());
        }

        String token = jwtTokenProvider.generateToken(user.getId(), user.getHandle());
        return new AuthUserResponse(
                user.getId(),
                user.getHandle(),
                user.getName(),
                MoneyFormatter.format(user.getBalance()),
                token,
                null,
                Instant.now()
        );
    }

    @Transactional(readOnly = true)
    public UserSummaryResponse getUserByHandle(String rawHandle) {
        String normalized = normalizeHandle(rawHandle);
        User user = userRepository.findByHandleIgnoreCase(normalized)
                .orElseThrow(() -> new UserNotFoundException(
                        "USER_NOT_FOUND",
                        "No user found with handle '@" + normalized + "'."
                ));

        return new UserSummaryResponse(
                user.getId(),
                user.getHandle(),
                user.getName()
        );
    }

    @Transactional(readOnly = true)
    public BalanceResponse getUserBalance(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(
                        "USER_NOT_FOUND",
                        "Authenticated user was not found."
                ));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new AccountInactiveException("This account is inactive.");
        }

        return new BalanceResponse(
                user.getId(),
                user.getHandle(),
                MoneyFormatter.format(user.getBalance()),
                user.getUpdatedAt()
        );
    }

    public static String normalizeHandle(String rawHandle) {
        String cleaned = rawHandle.trim().toLowerCase(Locale.ROOT);
        if (cleaned.startsWith("@")) {
            cleaned = cleaned.substring(1);
        }
        if (!cleaned.endsWith(HANDLE_DOMAIN)) {
            cleaned = cleaned + HANDLE_DOMAIN;
        }
        return cleaned;
    }

    private String generateUniqueHandle(String name) {
        String base = name.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");

        if (base.isEmpty()) {
            base = "user";
        }
        if (base.length() > 35) {
            base = base.substring(0, 35);
        }

        String candidate = base + HANDLE_DOMAIN;
        int suffix = 2;
        while (userRepository.existsByHandleIgnoreCase(candidate)) {
            candidate = base + "_" + suffix + HANDLE_DOMAIN;
            suffix++;
        }
        return candidate;
    }
}
