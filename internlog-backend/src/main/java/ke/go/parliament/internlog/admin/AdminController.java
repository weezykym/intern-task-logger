package ke.go.parliament.internlog.admin;

import jakarta.validation.Valid;
import ke.go.parliament.internlog.admin.dto.CreateInternRequest;
import ke.go.parliament.internlog.common.ApiResponse;
import ke.go.parliament.internlog.tasklog.dto.TaskLogDTO;
import ke.go.parliament.internlog.user.dto.UserDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Admin-facing endpoints. All require ROLE_ADMIN.
 *
 * Intern management:
 *   POST   /api/admin/interns              — create intern account
 *   GET    /api/admin/interns              — list all interns in this arm
 *   GET    /api/admin/interns?name=        — search interns by name
 *   GET    /api/admin/interns/{id}         — get single intern profile
 *   DELETE /api/admin/interns/{id}         — deactivate intern
 *
 * Task log review:
 *   GET    /api/admin/interns/{id}/tasks   — all logs for one intern
 *   GET    /api/admin/tasks/search         — search logs (name + date range)
 *
 * Export (PDF built in Phase 6):
 *   GET    /api/admin/interns/{id}/report  — download PDF report
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    // ── Intern management ─────────────────────────────────────────────────

    @PostMapping("/interns")
    public ResponseEntity<ApiResponse<UserDTO>> createIntern(
            @Valid @RequestBody CreateInternRequest request
    ) {
        UserDTO created = adminService.createIntern(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Intern account created successfully"));
    }

    /**
     * GET /api/admin/interns           → list all
     * GET /api/admin/interns?name=John → search by name
     */
    @GetMapping("/interns")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getInterns(
            @RequestParam(required = false) String name
    ) {
        List<UserDTO> interns = (name != null && !name.isBlank())
                ? adminService.searchInterns(name)
                : adminService.listInterns();
        return ResponseEntity.ok(ApiResponse.ok(interns));
    }

    @GetMapping("/interns/{id}")
    public ResponseEntity<ApiResponse<UserDTO>> getIntern(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getIntern(id)));
    }

    @DeleteMapping("/interns/{id}")
    public ResponseEntity<ApiResponse<Void>> deactivateIntern(@PathVariable UUID id) {
        adminService.deactivateIntern(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Intern account deactivated"));
    }

    // ── Task log review ───────────────────────────────────────────────────

    @GetMapping("/interns/{id}/tasks")
    public ResponseEntity<ApiResponse<List<TaskLogDTO>>> getInternTasks(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getInternLogs(id)));
    }

    /**
     * Search across all intern logs in this arm.
     * All params optional:
     *   ?name=John&from=2025-01-01&to=2025-03-31
     */
    @GetMapping("/tasks/search")
    public ResponseEntity<ApiResponse<List<TaskLogDTO>>> searchTasks(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        List<TaskLogDTO> results = adminService.searchLogs(name, from, to);
        return ResponseEntity.ok(ApiResponse.ok(results));
    }

    /**
     * Stub for PDF export — fully implemented in Phase 6 (PdfExportService).
     * Returns 501 Not Implemented until then so the frontend can wire the button early.
     */
    @GetMapping("/interns/{id}/report")
    public ResponseEntity<ApiResponse<Void>> downloadReport(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_IMPLEMENTED)
                .body(ApiResponse.error("PDF export will be available in the next release."));
    }
}
