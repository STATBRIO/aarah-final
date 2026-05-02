package com.aarah.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import com.aarah.backend.user.entity.User;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * JwtService (Create & validate tokens)
 *
 * <p>
 * This service handles all JWT related operations such as:
 *
 * <ul>
 *     <li>Generating JWT tokens</li>
 *     <li>Extracting information from JWT tokens</li>
 *     <li>Validating JWT tokens</li>
 * </ul>
 *
 * <p>
 * JWT is used for stateless authentication between the client and server.
 */
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    /**
     * Creates signing key
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    /**
     * Generate JWT token with role
     */
    public String generateToken(UserDetails userDetails, User user) {

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        String authority = RoleAuthorityMapper.mapToAuthority(
                user.getRole() != null ? user.getRole().getName() : null);
        claims.put("role", authority);
        claims.put("roles", List.of(authority));
        claims.put("status", user.getStatus().name());

        return Jwts.builder()
                .claims(claims)
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Extract email from token
     */
    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Reads {@code roles} (list) and/or {@code role} (string) claims for merging into Spring authorities.
     */
    public List<String> extractRoleStrings(String token) {
        return extractClaim(token, claims -> {
            Object roles = claims.get("roles");
            if (roles instanceof List<?> list) {
                return list.stream()
                        .map(Object::toString)
                        .filter(s -> s != null && !s.isBlank())
                        .toList();
            }
            Object role = claims.get("role");
            if (role != null) {
                return List.of(String.valueOf(role));
            }
            return List.of();
        });
    }

    /**
     * Extract any claim
     */
    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = extractAllClaims(token);
        return resolver.apply(claims);
    }

    /**
     * Extract all claims
     */
    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Validate token
     */
    public boolean isTokenValid(String token, String email) {

        String extractedEmail = extractEmail(token);

        return extractedEmail.equals(email) && !isTokenExpired(token);
    }

    /**
     * Check token expiry
     */
    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }
}
