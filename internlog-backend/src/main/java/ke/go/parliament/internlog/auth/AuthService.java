package ke.go.parliament.internlog.auth;

import ke.go.parliament.internlog.auth.dto.AuthResponse;
import ke.go.parliament.internlog.auth.dto.LoginRequest;
import ke.go.parliament.internlog.auth.dto.RefreshRequest;
import ke.go.parliament.internlog.user.User;
import ke.go.parliament.internlog.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Handles all authentication operations:
 *   - Login (email + password + arm)
 *   - Token refresh
 *   - Logout (revokes refresh token server-side)
 *
 * Refresh tokens are stored as SHA-256 hashes.
 * The raw token is only ever returned to the client — never stored.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtUtil jwtUtil;

    @Value("${app.jwt.refresh-token-expiry-days}")
    private int refreshTokenExpiryDays;

    // ── Login ──────────────────────────────────────────────────────────────

    /**
     * Authenticates the user against their arm-scoped credentials.
     * Returns a new access token + refresh token pair on success.
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        // Compound username format required by UserDetailsServiceImpl
        String compoundUsername = request.email() + "::" + request.arm().name();

        // This throws BadCredentialsException if wrong — caught by GlobalExceptionHandler
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(compoundUsername, request.password())
        );

        User user = userRepository.findByEmailAndArm(request.email(), request.arm())
                .orElseThrow(() -> new RuntimeException("User not found after authentication"));

        return buildAuthResponse(user);
    }

    // ── Refresh ────────────────────────────────────────────────────────────

    /**
     * Validates the refresh token, revokes it, and issues a fresh token pair.
     * Implements refresh token rotation — each refresh produces a brand-new pair.
     */
    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String tokenHash = hash(request.refreshToken());

        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalStateException("Invalid or unrecognised refresh token."));

        if (!storedToken.isValid()) {
            // Revoked or expired — could indicate token theft; revoke all user tokens
            refreshTokenRepository.revokeAllByUserId(storedToken.getUser().getId());
            throw new IllegalStateException("Refresh token is expired or has been revoked. Please log in again.");
        }

        // Rotate: revoke current token, issue a new pair
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        return buildAuthResponse(storedToken.getUser());
    }

    // ── Logout ─────────────────────────────────────────────────────────────

    /**
     * Revokes ALL active refresh tokens for the user.
     * Access tokens expire naturally (15 min) — no server-side blocklist needed.
     */
    @Transactional
    public void logout(java.util.UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
        log.info("All refresh tokens revoked for user {}", userId);
    }

    // ── Internal helpers ───────────────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user) {
        String accessToken  = jwtUtil.generateAccessToken(user);
        String rawRefresh   = generateRawRefreshToken();
        String hashedRefresh = hash(rawRefresh);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(hashedRefresh)
                .expiresAt(Instant.now().plus(refreshTokenExpiryDays, ChronoUnit.DAYS))
                .build();
        refreshTokenRepository.save(refreshToken);

        AuthResponse.UserInfo userInfo = new AuthResponse.UserInfo(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getArm(),
                user.getDepartment()
        );

        return new AuthResponse(accessToken, rawRefresh, userInfo);
    }

    /** Generate a cryptographically secure random token (256 bits) */
    private String generateRawRefreshToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** SHA-256 hash — what we store in the DB */
    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
