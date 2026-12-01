package com.example.ticketreservation.controller;

import com.example.ticketreservation.dto.AuthRequest;
import com.example.ticketreservation.dto.RegisterRequest;
import com.example.ticketreservation.service.AuthService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody RegisterRequest req, Authentication auth) {
        return authService.register(req, auth);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody AuthRequest req) {
        return authService.login(req);
    }
}
