package com.esprit.awd.identity.dto;

import java.util.List;

public class AuthResponse {

    private String tokenType = "Bearer";
    private String accessToken;
    private long expiresInMs;
    private String email;
    private List<String> roles;

    public AuthResponse() {}

    public AuthResponse(String accessToken, long expiresInMs, String email, List<String> roles) {
        this.accessToken = accessToken;
        this.expiresInMs = expiresInMs;
        this.email = email;
        this.roles = roles;
    }

    public String getTokenType() { return tokenType; }
    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    public long getExpiresInMs() { return expiresInMs; }
    public void setExpiresInMs(long expiresInMs) { this.expiresInMs = expiresInMs; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
}
