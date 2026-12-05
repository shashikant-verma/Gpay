package com.flowpay.controller;

import com.flowpay.dto.ApiResponse;
import com.flowpay.dto.AuthUserResponse;
import com.flowpay.dto.SigninRequest;
import com.flowpay.dto.SignupRequest;
import com.flowpay.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<AuthUserResponse>> signup(@Valid @RequestBody SignupRequest request) {
        AuthUserResponse data = userService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(
                        data,
                        "Account created successfully. You have been granted ₹10,000.00 in simulated funds."
                ));
    }

    @PostMapping("/signin")
    public ResponseEntity<ApiResponse<AuthUserResponse>> signin(@Valid @RequestBody SigninRequest request) {
        AuthUserResponse data = userService.signin(request);
        return ResponseEntity.ok(ApiResponse.ok(data, "Signed in successfully."));
    }
}
