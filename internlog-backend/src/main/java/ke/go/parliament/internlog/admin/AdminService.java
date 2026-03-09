package ke.go.parliament.internlog.admin;

import jakarta.persistence.EntityNotFoundException;
import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.common.TenantContext;
import ke.go.parliament.internlog.common.UserRole;
import ke.go.parliament.internlog.admin.dto.CreateInternRequest;
import ke.go.parliament.internlog.tasklog.TaskLog;
import ke.go.parliament.internlog.tasklog.TaskLogRepository;
import ke.go.parliament.internlog.tasklog.dto.TaskLogDTO;
import ke.go.parliament.internlog.user.User;
import ke.go.parliament.internlog.user.UserRepository;
import ke.go.parliament.internlog.user.dto.UserDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Admin operations — all scoped to the admin's arm (from JWT).
 *
 * Admins in one arm can view ALL interns in that arm regardless of department.
 * Zero cross-arm access — arm is always read from TenantContext, not from
 * any request parameter.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final TaskLogRepository taskLogRepository;
    private final TenantContext tenantContext;
    private final PasswordEncoder passwordEncoder;

    // ── Intern management ─────────────────────────────────────────────────

    /** List all active interns in this arm */
    @Transactional(readOnly = true)
    public List<UserDTO> listInterns() {
        ArmType arm = tenantContext.currentArm();
        return userRepository
                .findByArmAndRoleAndIsActiveTrue(arm, UserRole.INTERN)
                .stream()
                .map(UserDTO::from)
                .toList();
    }

    /** Search interns by partial name within this arm */
    @Transactional(readOnly = true)
    public List<UserDTO> searchInterns(String name) {
        ArmType arm = tenantContext.currentArm();
        return userRepository
                .searchInternsByName(arm, name)
                .stream()
                .map(UserDTO::from)
                .toList();
    }

    /** Get a single intern's profile — must be in same arm */
    @Transactional(readOnly = true)
    public UserDTO getIntern(UUID internId) {
        ArmType arm = tenantContext.currentArm();
        User intern = userRepository.findByIdAndArm(internId, arm)
                .orElseThrow(() -> new EntityNotFoundException("Intern not found."));
        return UserDTO.from(intern);
    }

    /** Create a new intern account in this admin's arm */
    @Transactional
    public UserDTO createIntern(CreateInternRequest request) {
        User admin = tenantContext.currentUser();
        ArmType arm = admin.getArm();

        if (userRepository.existsByEmailAndArm(request.email(), arm)) {
            throw new IllegalStateException(
                    "An account with email '" + request.email() + "' already exists in this arm."
            );
        }

        // Resolve supervisor: use provided ID if given, otherwise default to the creating admin
        User supervisor = admin;
        if (request.supervisorId() != null) {
            supervisor = userRepository.findByIdAndArm(request.supervisorId(), arm)
                    .orElseThrow(() -> new EntityNotFoundException("Supervisor not found in this arm."));
        }

        User intern = User.builder()
                .fullName(request.fullName())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.INTERN)
                .arm(arm)                      // inherited from admin's arm — never from request
                .department(request.department())
                .supervisor(supervisor)
                .build();

        User saved = userRepository.save(intern);
        log.info("Admin {} created intern {} in arm {}", admin.getId(), saved.getId(), arm);
        return UserDTO.from(saved);
    }

    /**
     * Deactivate (soft-delete) an intern account.
     * Their task log history is preserved for audit purposes.
     */
    @Transactional
    public void deactivateIntern(UUID internId) {
        ArmType arm = tenantContext.currentArm();

        User intern = userRepository.findByIdAndArm(internId, arm)
                .orElseThrow(() -> new EntityNotFoundException("Intern not found."));

        if (intern.getRole() != UserRole.INTERN) {
            throw new IllegalStateException("Only intern accounts can be deactivated this way.");
        }

        intern.setActive(false);
        userRepository.save(intern);
        log.info("Intern {} deactivated by admin in arm {}", internId, arm);
    }

    // ── Task log review ───────────────────────────────────────────────────

    /** Get all task logs for a specific intern in this arm */
    @Transactional(readOnly = true)
    public List<TaskLogDTO> getInternLogs(UUID internId) {
        ArmType arm = tenantContext.currentArm();

        // Verify the intern exists and belongs to this arm
        userRepository.findByIdAndArm(internId, arm)
                .orElseThrow(() -> new EntityNotFoundException("Intern not found."));

        return taskLogRepository
                .findByIntern_IdAndArmOrderByTaskDateDesc(internId, arm)
                .stream()
                .map(TaskLogDTO::from)
                .toList();
    }

    /**
     * Search task logs across all interns in this arm.
     * All parameters are optional — passing none returns all logs.
     */
    @Transactional(readOnly = true)
    public List<TaskLogDTO> searchLogs(String name, LocalDate from, LocalDate to) {
        ArmType arm = tenantContext.currentArm();
        return taskLogRepository
                .adminSearch(arm, name, from, to)
                .stream()
                .map(TaskLogDTO::from)
                .toList();
    }

    /**
     * Fetch logs for PDF export — filtered by intern and optional date range.
     * Returns the intern profile alongside logs for the report header.
     */
    @Transactional(readOnly = true)
    public ExportData getExportData(UUID internId, LocalDate from, LocalDate to) {
        ArmType arm = tenantContext.currentArm();

        User intern = userRepository.findByIdAndArm(internId, arm)
                .orElseThrow(() -> new EntityNotFoundException("Intern not found."));

        List<TaskLog> logs = taskLogRepository.findForExport(internId, arm, from, to);

        return new ExportData(intern, logs);
    }

    /** Container for PDF export data — intern profile + their logs */
    public record ExportData(User intern, List<TaskLog> logs) {}
}
