package com.jawad.pulselink.controller;

import com.jawad.pulselink.dto.request.LoginRequest;
import com.jawad.pulselink.dto.response.TokenResponse;
import com.jawad.pulselink.security.jwt.JwtTokenService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtTokenService jwtTokenService;

    public AuthController(AuthenticationManager authManager, JwtTokenService jwtTokenService) {
        this.authManager = authManager;
        this.jwtTokenService = jwtTokenService;
    }

    @PostMapping("/token")
    public ResponseEntity<TokenResponse> issueToken(@Valid @RequestBody LoginRequest request) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        String token = jwtTokenService.issueToken(auth);
        return ResponseEntity.ok(TokenResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresInSeconds(86400L)
                .username(auth.getName())
                .grantedRoles(auth.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet()))
                .build());
    }
}
