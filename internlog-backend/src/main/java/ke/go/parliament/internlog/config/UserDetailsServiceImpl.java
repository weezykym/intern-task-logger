package ke.go.parliament.internlog.config;

import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Custom UserDetailsService.
 *
 * NOTE: Spring's AuthenticationManager calls loadUserByUsername(email)
 * during the login flow. However, since we require arm on login, the
 * actual arm-scoped lookup happens in AuthService — this implementation
 * is a fallback required by Spring Security's contract.
 *
 * We use a compound username format: "email::ARM" during the internal
 * authentication process so the arm is available here too.
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * username format: "email::ARM_TYPE"
     * e.g. "john@senate.parliament.go.ke::SENATE"
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String[] parts = username.split("::");
        if (parts.length != 2) {
            throw new UsernameNotFoundException("Invalid username format");
        }

        String email = parts[0];
        ArmType arm;
        try {
            arm = ArmType.valueOf(parts[1]);
        } catch (IllegalArgumentException e) {
            throw new UsernameNotFoundException("Unknown arm: " + parts[1]);
        }

        return userRepository.findByEmailAndArm(email, arm)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found: " + email + " in arm " + arm));
    }
}
