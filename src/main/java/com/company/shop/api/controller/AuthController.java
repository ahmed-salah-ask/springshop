package com.company.shop.api.controller;

import com.company.shop.api.dto.auth.LoginRequest;
import com.company.shop.api.dto.auth.LoginResponse;
import com.company.shop.api.dto.auth.LoginResponse.UserInfo;
import com.company.shop.application.service.AuthService;
import com.company.shop.domain.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Authentication endpoints")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticate user and receive JWT token")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        logger.info("TRANSACTION: Login attempt for username: {}", request.getUsername());
        
        try {
            LoginResponse response = authService.login(request);
            MDC.put("userId", String.valueOf(response.getUser().getId()));
            MDC.put("username", response.getUser().getUsername());
            logger.info("TRANSACTION: Login successful - userId: {}, username: {}, role: {}", 
                    response.getUser().getId(), response.getUser().getUsername(), response.getUser().getRole());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("TRANSACTION: Login failed for username: {} - Error: {}", request.getUsername(), e.getMessage());
            throw e;
        }
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user", description = "Get information about the currently authenticated user")
    public ResponseEntity<UserInfo> getCurrentUser(Authentication authentication) {
        logger.info("TRANSACTION: Get current user request - username: {}", authentication.getName());
        
        try {
            User user = authService.getCurrentUser(authentication.getName());
            UserInfo userInfo = new UserInfo(
                    user.getId(),
                    user.getUsername(),
                    user.getRole()
            );
            MDC.put("userId", String.valueOf(user.getId()));
            MDC.put("username", user.getUsername());
            logger.info("TRANSACTION: Get current user successful - userId: {}, username: {}, role: {}", 
                    user.getId(), user.getUsername(), user.getRole());
            return ResponseEntity.ok(userInfo);
        } catch (Exception e) {
            logger.error("TRANSACTION: Get current user failed - username: {} - Error: {}", 
                    authentication.getName(), e.getMessage());
            throw e;
        }
    }
}

