package com.project.back_end.controllers;

import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("${api.path}auth")
public class AuthController {

    private final Service service;
    private final TokenService tokenService;

    public AuthController(Service service, TokenService tokenService) {
        this.service = service;
        this.tokenService = tokenService;
    }

    @PostMapping("/logout/{token}")
    public ResponseEntity<Map<String, Object>> logout(@PathVariable String token) {
        try {
            String role = tokenService.extractRole(token);
            if (!service.validateToken(token, role)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid or expired token"));
            }
            tokenService.revokeToken(token);
            return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
        } catch (RuntimeException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid or expired token"));
        }
    }
}
