package com.edusynapse.dto;


public final class AuthDto {
    private AuthDto() {}
    // Credentials are checked in AuthService (open-login demo mode accepts anything).
    public record LoginRequest(String email, String password) {}
    public record AuthConfig(boolean openLogin) {}
    public record UserInfo(Long id, String name, String email, String role, Long branchId, String branchName) {}
    public record LoginResponse(String token, long expiresInMinutes, UserInfo user) {}
}
