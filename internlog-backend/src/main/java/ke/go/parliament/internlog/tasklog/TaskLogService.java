package ke.go.parliament.internlog.tasklog;

import jakarta.persistence.EntityNotFoundException;
import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.common.TenantContext;
import ke.go.parliament.internlog.tasklog.dto.TaskLogDTO;
import ke.go.parliament.internlog.tasklog.dto.TaskLogRequest;
import ke.go.parliament.internlog.user.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Intern-facing task log operations.
 *
 * Tenant isolation strategy:
 *   - arm is always read from TenantContext (the JWT), never from request body
 *   - internId is always the currently authenticated user for write operations
 *   - reads are additionally guarded with arm match checks
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskLogService {

    private final TaskLogRepository taskLogRepository;
    private final TenantContext tenantContext;

    // ── Submit a new task log ──────────────────────────────────────────────

    /**
     * Creates a new task log for today (or any past date).
     * One log per intern per date — duplicate submissions are rejected.
     */
    @Transactional
    public TaskLogDTO submit(TaskLogRequest request) {
        User intern = tenantContext.currentUser();
        ArmType arm = intern.getArm();   // always from JWT, never from request

        // Guard: one log per date per intern
        if (taskLogRepository.existsByIntern_IdAndTaskDate(intern.getId(), request.taskDate())) {
            throw new IllegalStateException(
                    "A task log already exists for " + request.taskDate() +
                    ". Use the edit function to update it within 48 hours of submission."
            );
        }

        TaskLog log = TaskLog.builder()
                .intern(intern)
                .arm(arm)                              // denormalised from intern
                .taskDate(request.taskDate())
                .taskDescription(request.taskDescription())
                .collaboratedWith(request.collaboratedWith())
                .build();

        TaskLog saved = taskLogRepository.save(log);
        return TaskLogDTO.from(saved);
    }

    // ── Update within the 48-hour window ──────────────────────────────────

    /**
     * Updates an existing task log.
     * Only the intern who created it can update it.
     * Only allowed within 48 hours of the original submission.
     */
    @Transactional
    public TaskLogDTO update(UUID logId, TaskLogRequest request) {
        User intern = tenantContext.currentUser();
        ArmType arm = intern.getArm();

        TaskLog log = taskLogRepository.findByIdAndArm(logId, arm)
                .orElseThrow(() -> new EntityNotFoundException("Task log not found."));

        // Ownership check: only the intern who created it can edit
        if (!log.getIntern().getId().equals(intern.getId())) {
            throw new AccessDeniedException("You can only edit your own task logs.");
        }

        // 48-hour window check (business rule on the entity)
        if (!log.isEditable()) {
            throw new IllegalStateException(
                    "This task log is no longer editable. " +
                    "Task logs become read-only 48 hours after submission."
            );
        }

        log.setTaskDescription(request.taskDescription());
        log.setCollaboratedWith(request.collaboratedWith());
        // taskDate is intentionally NOT updatable after submission

        TaskLog updated = taskLogRepository.save(log);
        return TaskLogDTO.from(updated);
    }

    // ── Intern views own history ───────────────────────────────────────────

    /**
     * Returns all task logs for the currently authenticated intern,
     * ordered newest-first.
     */
    @Transactional(readOnly = true)
    public List<TaskLogDTO> getMyLogs() {
        User intern = tenantContext.currentUser();
        return taskLogRepository
                .findByIntern_IdAndArmOrderByTaskDateDesc(intern.getId(), intern.getArm())
                .stream()
                .map(TaskLogDTO::from)
                .toList();
    }

    /**
     * Returns a single task log by ID.
     * Validates ownership and arm membership.
     */
    @Transactional(readOnly = true)
    public TaskLogDTO getMyLog(UUID logId) {
        User intern = tenantContext.currentUser();

        TaskLog log = taskLogRepository.findByIdAndArm(logId, intern.getArm())
                .orElseThrow(() -> new EntityNotFoundException("Task log not found."));

        // Ownership check
        if (!log.getIntern().getId().equals(intern.getId())) {
            throw new AccessDeniedException("Access denied.");
        }

        return TaskLogDTO.from(log);
    }
}
