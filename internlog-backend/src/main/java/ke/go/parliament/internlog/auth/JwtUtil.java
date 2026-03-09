package ke.go.parliament.internlog.auth;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.common.UserRole;
import ke.go.parliament.internlog.user.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

/**
 * Handles JWT access token creation and parsing.
 *
 * Claims embedded in every token:
 *   sub  — user UUID
 *   role — INTERN | ADMIN
 *   arm  — SENATE | NATIONAL_ASSEMBLY | JOINT_PARLIAMENTARY_SERVICE
 *
 * The arm claim is the tenant discriminator.
 * Security filters extract it and enforce isolation downstream.
 */
@Slf4j
@Component
public class JwtUtil {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_ARM  = "arm";

    private final SecretKey signingKey;
    private final long accessTokenExpiryMs;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-expiry-ms}") long accessTokenExpiryMs
    ) {
        // Key must be at least 256 bits for HS256
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpiryMs = accessTokenExpiryMs;
    }

    /** Generate a signed access token for the given user */
    public String generateAccessToken(User user) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiryMs);

        return Jwts.builder()
                .subject(user.getId().toString())
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_ARM,  user.getArm().name())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    /** Extract the user UUID from a token (already validated) */
    public UUID extractUserId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    /** Extract the arm claim */
    public ArmType extractArm(String token) {
        return ArmType.valueOf(parseClaims(token).get(CLAIM_ARM, String.class));
    }

    /** Extract the role claim */
    public UserRole extractRole(String token) {
        return UserRole.valueOf(parseClaims(token).get(CLAIM_ROLE, String.class));
    }

    /** Returns true if the token is structurally valid and not expired */
    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
