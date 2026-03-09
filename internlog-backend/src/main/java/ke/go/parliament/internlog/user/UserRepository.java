package ke.go.parliament.internlog.user;

import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.common.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * All queries are scoped by arm.
 * NEVER call findById(id) alone in a service — always use findByIdAndArm().
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Auth: look up a user by email AND arm.
     * Prevents a SENATE user from logging in with an NA account.
     */
    Optional<User> findByEmailAndArm(String email, ArmType arm);

    /**
     * Fetch any single user ensuring they belong to the given arm.
     * Use this everywhere instead of findById() to enforce tenant isolation.
     */
    Optional<User> findByIdAndArm(UUID id, ArmType arm);

    /**
     * Admin: list all interns in this arm (active only).
     */
    List<User> findByArmAndRoleAndIsActiveTrue(ArmType arm, UserRole role);

    /**
     * Admin: search interns by partial full name (case-insensitive) within arm.
     */
    @Query("""
        SELECT u FROM User u
        WHERE u.arm = :arm
          AND u.role = 'INTERN'
          AND u.isActive = true
          AND LOWER(u.fullName) LIKE LOWER(CONCAT('%', :name, '%'))
        ORDER BY u.fullName
    """)
    List<User> searchInternsByName(@Param("arm") ArmType arm,
                                   @Param("name") String name);

    /**
     * Check uniqueness before creating a new user.
     */
    boolean existsByEmailAndArm(String email, ArmType arm);
}
