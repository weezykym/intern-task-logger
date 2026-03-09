package ke.go.parliament.internlog.tasklog.dto;

import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.tasklog.TaskLog;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Outbound representation of a TaskLog.
 *
 * isEditable is computed from the entity — never stored as a DB column.
 * The frontend uses it to decide whether to show the Edit button.
 */
public record TaskLogDTO(
        UUID id,
        UUID internId,
        String internName,
        ArmType arm,
        LocalDate taskDate,
        String taskDescription,
        String collaboratedWith,
        boolean isEditable,
        Instant createdAt,
        Instant updatedAt
) {
    /** Map from entity to DTO */
    public static TaskLogDTO from(TaskLog log) {
        return new TaskLogDTO(
                log.getId(),
                log.getIntern().getId(),
                log.getIntern().getFullName(),
                log.getArm(),
                log.getTaskDate(),
                log.getTaskDescription(),
                log.getCollaboratedWith(),
                log.isEditable(),
                log.getCreatedAt(),
                log.getUpdatedAt()
        );
    }
}
