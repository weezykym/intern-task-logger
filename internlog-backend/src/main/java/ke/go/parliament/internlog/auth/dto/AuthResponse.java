package ke.go.parliament.internlog.auth.dto;

import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.common.UserRole;

import java.util.UUID;

/**
 * Returned by POST /api/auth/login and POST /api/auth/refresh
 *
 * The frontend stores accessToken in memory.
 * refreshToken should be stored in Tauri's secure store (OS keychain),
 * NOT in localStorage or sessionStorage.
 *
 * userInfo is included so the frontend can immediately render
 * the correct role-based UI without an extra API call.
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserInfo userInfo
) {
    public record UserInfo(
            UUID id,
            String fullName,
            String email,
            UserRole role,
            ArmType arm,
            String department
    ) {}
}
