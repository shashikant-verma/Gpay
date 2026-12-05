package com.flowpay.controller;

import com.flowpay.dto.ApiResponse;
import com.flowpay.dto.BalanceResponse;
import com.flowpay.dto.UserSummaryResponse;
import com.flowpay.security.FlowPayUserPrincipal;
import com.flowpay.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/balance")
    public ResponseEntity<ApiResponse<BalanceResponse>> getBalance(
            @AuthenticationPrincipal FlowPayUserPrincipal principal
    ) {
        BalanceResponse data = userService.getUserBalance(principal.userId());
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @GetMapping("/{handle}")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> getUserByHandle(@PathVariable String handle) {
        UserSummaryResponse data = userService.getUserByHandle(handle);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }
}
