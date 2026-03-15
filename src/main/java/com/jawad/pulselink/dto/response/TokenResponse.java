package com.jawad.pulselink.dto.response;

import java.util.Set;

public class TokenResponse {
    private String accessToken;
    private String tokenType;
    private long expiresInSeconds;
    private String username;
    private Set<String> grantedRoles;

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final TokenResponse r = new TokenResponse();
        public Builder accessToken(String v)       { r.accessToken = v; return this; }
        public Builder tokenType(String v)         { r.tokenType = v; return this; }
        public Builder expiresInSeconds(long v)    { r.expiresInSeconds = v; return this; }
        public Builder username(String v)          { r.username = v; return this; }
        public Builder grantedRoles(Set<String> v) { r.grantedRoles = v; return this; }
        public TokenResponse build()               { return r; }
    }

    public String getAccessToken() { return accessToken; }
    public String getTokenType() { return tokenType; }
    public long getExpiresInSeconds() { return expiresInSeconds; }
    public String getUsername() { return username; }
    public Set<String> getGrantedRoles() { return grantedRoles; }
}
