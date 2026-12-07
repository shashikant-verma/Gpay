package com.flowpay.service;

import com.flowpay.dto.AuthUserResponse;
import com.flowpay.dto.SigninRequest;
import com.flowpay.dto.SignupRequest;
import com.flowpay.entity.User;
import com.flowpay.exception.AccountInactiveException;
import com.flowpay.exception.InvalidCredentialsException;
import com.flowpay.exception.PhoneAlreadyRegisteredException;
import com.flowpay.exception.UserNotFoundException;
import com.flowpay.repository.DemoTransactionRepository;
import com.flowpay.repository.IdempotencyKeyRepository;
import com.flowpay.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DemoTransactionRepository transactionRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @BeforeEach
    void cleanDatabase() {
        idempotencyKeyRepository.deleteAll();
        transactionRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void signup_createsUserWithInitialBalanceAndJwt() {
        AuthUserResponse response = userService.signup(
                new SignupRequest("John Doe", "+919876543210", "1234")
        );

        assertThat(response.id()).isNotNull();
        assertThat(response.handle()).isEqualTo("john_doe@flowpay");
        assertThat(response.balance()).isEqualTo("10000.00");
        assertThat(response.jwtToken()).isNotBlank();
    }

    @Test
    void signup_duplicatePhone_throwsConflict() {
        userService.signup(new SignupRequest("John Doe", "+919876543210", "1234"));

        assertThatThrownBy(() -> userService.signup(
                new SignupRequest("Jane Doe", "+919876543210", "5678")
        )).isInstanceOf(PhoneAlreadyRegisteredException.class);
    }

    @Test
    void signin_validCredentials_returnsTokenAndUpdatesFcmToken() {
        userService.signup(new SignupRequest("John Doe", "+919876543210", "1234"));

        AuthUserResponse signin = userService.signin(
                new SigninRequest("+919876543210", "1234", "fcm-device-token-123")
        );

        assertThat(signin.handle()).isEqualTo("john_doe@flowpay");
        assertThat(signin.jwtToken()).isNotBlank();
        assertThat(userRepository.findByPhoneNumber("+919876543210").orElseThrow().getFcmToken())
                .isEqualTo("fcm-device-token-123");
    }

    @Test
    void signin_invalidPin_throwsInvalidCredentials() {
        userService.signup(new SignupRequest("John Doe", "+919876543210", "1234"));

        assertThatThrownBy(() -> userService.signin(
                new SigninRequest("+919876543210", "9999", null)
        )).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void signin_unknownPhone_throwsUserNotFound() {
        assertThatThrownBy(() -> userService.signin(
                new SigninRequest("+919000000000", "1234", null)
        )).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void signin_inactiveUser_throwsAccountInactive() {
        AuthUserResponse created = userService.signup(new SignupRequest("Inactive User", "+919876543299", "1234"));
        User user = userRepository.findById(created.id()).orElseThrow();
        user.setIsActive(Boolean.FALSE);
        userRepository.save(user);

        assertThatThrownBy(() -> userService.signin(
                new SigninRequest("+919876543299", "1234", null)
        )).isInstanceOf(AccountInactiveException.class);
    }

    @Test
    void getUserBalance_inactiveUser_throwsAccountInactive() {
        AuthUserResponse created = userService.signup(new SignupRequest("Inactive User", "+919876543298", "1234"));
        User user = userRepository.findById(created.id()).orElseThrow();
        user.setIsActive(Boolean.FALSE);
        userRepository.save(user);

        assertThatThrownBy(() -> userService.getUserBalance(created.id()))
                .isInstanceOf(AccountInactiveException.class);
    }
}
