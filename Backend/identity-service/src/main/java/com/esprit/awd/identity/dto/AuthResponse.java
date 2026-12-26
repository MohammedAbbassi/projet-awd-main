package com.esprit.awd.identity.dto;

import java.util.List;

public class AuthResponse {

    private String tokenType = "Bearer";
    private String accessToken;
    private String refreshToken;
    private long expiresInMs;
    private String email;
    private List<String> roles;
    private String instance;
    private String message;

    public AuthResponse() {}

    public AuthResponse(String accessToken, long expiresInMs, String email, List<String> roles) {
        this(accessToken, expiresInMs, email, roles, null, null);
    }

    public AuthResponse(String accessToken, long expiresInMs, String email, List<String> roles, String instance, String message) {
        this.accessToken = accessToken;
        this.expiresInMs = expiresInMs;
        this.email = email;
        this.roles = roles;
        this.instance = instance;
        this.message = message;
    }

    public AuthResponse(String accessToken, String refreshToken, long expiresInMs, String email, List<String> roles, String instance, String message) {
        this(accessToken, expiresInMs, email, roles, instance, message);
        this.refreshToken = refreshToken;
    }

    public String getTokenType() { return tokenType; }
    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    public long getExpiresInMs() { return expiresInMs; }
    public void setExpiresInMs(long expiresInMs) { this.expiresInMs = expiresInMs; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
    public String getInstance() { return instance; }
    public void setInstance(String instance) { this.instance = instance; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
