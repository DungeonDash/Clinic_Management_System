package com.project.back_end.services;

import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenService {

    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final String secret;
    private final long expirationMs;
    // Process-local deny-list; replace with shared persistent storage if running multiple instances.
    private final Map<String, Long> revokedTokens = new ConcurrentHashMap<>();

    public TokenService(AdminRepository adminRepository,
                        DoctorRepository doctorRepository,
                        PatientRepository patientRepository,
                        @Value("${jwt.secret}") String secret,
                        @Value("${jwt.expiration-ms:604800000}") long expirationMs) {
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.secret = secret;
        this.expirationMs = expirationMs;
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("jwt.secret must contain at least 32 UTF-8 bytes");
        }
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String subject, String role) {
        Date issuedAt = new Date();
        Date expiration = new Date(issuedAt.getTime() + expirationMs);
        return Jwts.builder()
                .subject(subject)
                .claim("role", role.toLowerCase())
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(signingKey())
                .compact();
    }

    /** Compatibility overload; callers should provide an explicit role. */
    public String generateToken(String subject) {
        return generateToken(subject, "user");
    }

    public String extractEmail(String token) {
        return extractSubject(token);
    }

    public String extractSubject(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return parseClaims(token).get("role", String.class);
    }

    public boolean validateToken(String token, String requestedRole) {
        try {
            String compactToken = normalizeToken(token);
            removeExpiredRevocations();
            if (revokedTokens.containsKey(compactToken)) return false;

            Claims claims = parseClaims(compactToken);
            String subject = claims.getSubject();
            String role = claims.get("role", String.class);
            if (subject == null || role == null || !role.equalsIgnoreCase(requestedRole)) {
                return false;
            }

            return switch (requestedRole.toLowerCase()) {
                case "admin" -> adminRepository.findByUsername(subject).isPresent();
                case "doctor" -> doctorRepository.findByEmail(subject).isPresent();
                case "patient" -> patientRepository.findByEmail(subject).isPresent();
                default -> false;
            };
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public void revokeToken(String token) {
        Claims claims = parseClaims(token);
        if (claims.getExpiration() != null) {
            String compactToken = normalizeToken(token);
            revokedTokens.put(compactToken, claims.getExpiration().getTime());
        }
    }

    private void removeExpiredRevocations() {
        long now = System.currentTimeMillis();
        revokedTokens.entrySet().removeIf(entry -> entry.getValue() <= now);
    }

    private String normalizeToken(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token is required");
        }
        return token.startsWith("Bearer ") ? token.substring(7) : token;
    }

    private Claims parseClaims(String token) {
        String compactToken = normalizeToken(token);
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(compactToken)
                .getPayload();
    }
}
