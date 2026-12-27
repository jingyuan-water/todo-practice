package com.example.demo;

public class TokenResponse {
    private String accessToken;
    private String refreshToken;
    private long accessExpiresIn;
    private long refreshExpiresIn;

    public TokenResponse(String accessToken, String refreshToken, long accessExpiresIn, long refreshExpiresIn) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.accessExpiresIn = accessExpiresIn;
        this.refreshExpiresIn = refreshExpiresIn;
    }
    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public long getAccessExpiresIn() { return accessExpiresIn; }
    public long getRefreshExpiresIn() { return refreshExpiresIn; }

}
