package com.edusynapse.controller;

import com.edusynapse.dto.AuthDto;
import com.edusynapse.service.AuthService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;
    public AuthController(AuthService service) { this.service = service; }

    @PostMapping("/login")
    public AuthDto.LoginResponse login(@RequestBody AuthDto.LoginRequest req) { return service.login(req); }

    @GetMapping("/config")
    public AuthDto.AuthConfig config() { return service.config(); }

    @GetMapping("/me")
    public AuthDto.UserInfo me(Authentication auth) { return service.me(auth.getName()); }
}
