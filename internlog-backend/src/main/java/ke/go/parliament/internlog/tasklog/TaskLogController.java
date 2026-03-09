package ke.go.parliament.internlog.tasklog;

import jakarta.validation.Valid;
import ke.go.parliament.internlog.common.ApiResponse;
import ke.go.parliament.internlog.tasklog.dto.TaskLogDTO;
import ke.go.parliament.internlog.tasklog.dto.TaskLogRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Intern-facing task log endpoints.
 * All routes require ROLE_INTERN.
 *
 * POST   /api/tasks          — submit a new daily task log
 * GET    /api/tasks/my       — get own task history (all logs, newest first)
 * GET    /api/tasks/my/{id}  — get a specific log by ID
 * PUT    /api/tasks/{id}     — update a log (within 48-hour window)
 */
@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
@PreAuthorize("hasRole('INTERN')")   // all methods in this controller require INTERN role
public class TaskLogController {

    private final TaskLogService taskLogService;

    /**
     * Submit a new daily task log.
     * Returns 201 Created with the saved log.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<TaskLogDTO>> submit(
            @Valid @RequestBody TaskLogRequest request
    ) {
        TaskLogDTO saved = taskLogService.submit(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(saved, "Task log submitted successfully"));
    }

    /**
     * Get all task logs for the authenticated intern, newest first.
     */
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<TaskLogDTO>>> getMyLogs() {
        List<TaskLogDTO> logs = taskLogService.getMyLogs();
        return ResponseEntity.ok(ApiResponse.ok(logs));
    }

    /**
     * Get a specific task log by ID.
     * Returns 404 if not found or if it belongs to another intern.
     */
    @GetMapping("/my/{id}")
    public ResponseEntity<ApiResponse<TaskLogDTO>> getMyLog(
            @PathVariable UUID id
    ) {
        TaskLogDTO log = taskLogService.getMyLog(id);
        return ResponseEntity.ok(ApiResponse.ok(log));
    }

    /**
     * Update a task log within the 48-hour edit window.
     * Returns 409 Conflict if the window has closed.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TaskLogDTO>> update(
            @PathVariable UUID id,
            @Valid @RequestBody TaskLogRequest request
    ) {
        TaskLogDTO updated = taskLogService.update(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Task log updated"));
    }
}
