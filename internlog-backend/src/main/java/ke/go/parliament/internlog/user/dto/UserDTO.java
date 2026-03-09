package ke.go.parliament.internlog.user.dto;

import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.common.UserRole;
import ke.go.parliament.internlog.user.User;

import java.time.Instant;
import java.util.UUID;

/**
 * Safe outbound user representation.
 * Never includes passwordHash.
 */
public record UserDTO(
        UUID id,
        String fullName,
        String email,
        UserRole role,
        ArmType arm,
        String department,
        UUID supervisorId,
        String supervisorName,
        boolean isActive,
        Instant createdAt
) {
    public static UserDTO from(User user) {
        return new UserDTO(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getArm(),
                user.getDepartment(),
                user.getSupervisor() != null ? user.getSupervisor().getId() : null,
                user.getSupervisor() != null ? user.getSupervisor().getFullName() : null,
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
