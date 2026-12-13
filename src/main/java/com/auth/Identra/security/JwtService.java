package com.auth.Identra.security;

import com.auth.Identra.entity.Permissions;
import com.auth.Identra.entity.Roles;
import com.auth.Identra.entity.Users;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    @Value("${jwt.secretKey}")
    private String jwtSecretKey;

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
    }


    public String generateAccessToken(Users user, UUID sessionId) {
        List<String> roles = user.getRoles()
                .stream()
                .map(Roles::getRole)
                .distinct()
                .toList();

        List<String> permissions = user.getRoles()
                .stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(Permissions::getPermissionKey)
                .distinct()
                .toList();

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(user.getId().toString())
                .id(UUID.randomUUID().toString())
                .claim("tokenType", "ACCESS")
                .claim("sessionId", sessionId.toString())
                .claim("roles", roles)
                .claim("permissions", permissions)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(1000L * 60 * 10)))
                .signWith(getSecretKey())
                .compact();
    }

    public String generateRefreshToken(
            Users user,
            UUID sessionId,
            UUID familyId
    ) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(user.getId().toString())
                .id(UUID.randomUUID().toString())
                .claim("tokenType", "REFRESH")
                .claim("sessionId", sessionId.toString())
                .claim("familyId", familyId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(30L * 24 * 60 * 60)))
                .signWith(getSecretKey())
                .compact();
    }

    // Parse and validate token
    public Jws<Claims> parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token);
    }

    // Get all claims from token
    public Claims getClaims(String token) {
        return parseToken(token).getPayload();
    }

    // Get user UUID from token
    public UUID getUserIdFromToken(String token) {
        return UUID.fromString(getClaims(token).getSubject());
    }

    // Get token ID (jti)
    public String getTokenId(String token) {
        return getClaims(token).getId();
    }

    // Check whether token is an access token
    public boolean isAccessToken(String token) {
        return "ACCESS".equals(
                getClaims(token).get("tokenType", String.class)
        );
    }

    // Check whether token is a refresh token
    public boolean isRefreshToken(String token) {
        return "REFRESH".equals(
                getClaims(token).get("tokenType", String.class)
        );
    }

    // Get roles from token
    public List<String> getRoles(String token) {
        return getClaims(token).get("roles", List.class);
    }

    // Get permissions from token
    public List<String> getPermissions(String token) {
        return getClaims(token).get("permissions", List.class);
    }

    // Get expiration date
    public Date getExpiration(String token) {
        return getClaims(token).getExpiration();
    }

}
