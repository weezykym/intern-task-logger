package ke.go.parliament.internlog.common;

import ke.go.parliament.internlog.user.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Convenience helper used by every service layer method.
 *
 * Instead of passing arm as a parameter through every method signature,
 * services call TenantContext.currentArm() to get the arm of the
 * authenticated user from the SecurityContext.
 *
 * This ensures arm is always sourced from the JWT — never from
 * user-supplied request data.
 */
@Component
public class TenantContext {

    /** Returns the arm of the currently authenticated user */
    public ArmType currentArm() {
        return currentUser().getArm();
    }

    /** Returns the full User object of the authenticated principal */
    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof User user)) {
            throw new IllegalStateException("No authenticated user in context");
        }
        return user;
    }

    /** Convenience: get the authenticated user's ID */
    public java.util.UUID currentUserId() {
        return currentUser().getId();
    }

    /** Convenience: get the authenticated user's role */
    public ke.go.parliament.internlog.common.UserRole currentRole() {
        return currentUser().getRole();
    }
}
