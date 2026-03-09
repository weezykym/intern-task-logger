package ke.go.parliament.internlog.auth;

import jakarta.validation.Valid;
import ke.go.parliament.internlog.auth.dto.AuthResponse;
import ke.go.parliament.internlog.auth.dto.LoginRequest;
import ke.go.parliament.internlog.auth.dto.RefreshRequest;
import ke.go.parliament.internlog.common.ApiResponse;
import ke.go.parliament.internlog.common.TenantContext;
import ke.go.parliament.internlog.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication endpoints.
 *
 * POST /api/auth/login    — public
 * POST /api/auth/refresh  — public (uses refresh token)
 * POST /api/auth/logout   — authenticated
 * GET  /api/auth/me       — authenticated (returns current user info)
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final TenantContext tenantContext;

    /**
     * Login with email + password + arm.
     * Returns access token, refresh token, and user info.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Login successful"));
    }

    /**
     * Exchange a valid refresh token for a new access + refresh token pair.
     * The old refresh token is revoked immediately (rotation).
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshRequest request
    ) {
        AuthResponse response = authService.refresh(request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Token refreshed"));
    }

    /**
     * Revoke all refresh tokens for the current user.
     * Access token expires naturally in 15 minutes.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal User currentUser
    ) {
        authService.logout(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.ok(null, "Logged out successfully"));
    }

    /**
     * Returns the current user's profile.
     * Useful for frontend to restore session state on app load.
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthResponse.UserInfo>> me(
            @AuthenticationPrincipal User currentUser
    ) {
        AuthResponse.UserInfo info = new AuthResponse.UserInfo(
                currentUser.getId(),
                currentUser.getFullName(),
                currentUser.getEmail(),
                currentUser.getRole(),
                currentUser.getArm(),
                currentUser.getDepartment()
        );
        return ResponseEntity.ok(ApiResponse.ok(info));
    }
}
