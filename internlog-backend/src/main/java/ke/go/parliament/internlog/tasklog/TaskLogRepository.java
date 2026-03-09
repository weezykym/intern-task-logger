package ke.go.parliament.internlog.tasklog;

import ke.go.parliament.internlog.common.ArmType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * All queries are scoped by arm (tenant isolation).
 * NEVER query by internId alone — always include arm.
 */
public interface TaskLogRepository extends JpaRepository<TaskLog, UUID> {

    /**
     * Intern: fetch own logs, newest first.
     */
    List<TaskLog> findByIntern_IdAndArmOrderByTaskDateDesc(UUID internId, ArmType arm);

    /**
     * Admin: fetch all logs for a specific intern in this arm.
     */
    List<TaskLog> findByIntern_IdAndArmOrderByTaskDateDesc(UUID internId,
                                                           ArmType arm,
                                                           org.springframework.data.domain.Sort sort);

    /**
     * Safe single-log fetch — ensures the log belongs to this arm.
     */
    Optional<TaskLog> findByIdAndArm(UUID id, ArmType arm);

    /**
     * Admin search: logs for interns whose name matches, within date range and arm.
     */
    @Query("""
        SELECT tl FROM TaskLog tl
        JOIN tl.intern u
        WHERE tl.arm = :arm
          AND u.isActive = true
          AND (:name IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:from IS NULL OR tl.taskDate >= :from)
          AND (:to   IS NULL OR tl.taskDate <= :to)
        ORDER BY tl.taskDate DESC, u.fullName ASC
    """)
    List<TaskLog> adminSearch(@Param("arm")  ArmType arm,
                              @Param("name") String name,
                              @Param("from") LocalDate from,
                              @Param("to")   LocalDate to);

    /**
     * PDF export: all logs for one intern in a date range, ordered by date.
     * arm guard ensures cross-tenant export is impossible.
     */
    @Query("""
        SELECT tl FROM TaskLog tl
        WHERE tl.intern.id = :internId
          AND tl.arm = :arm
          AND (:from IS NULL OR tl.taskDate >= :from)
          AND (:to   IS NULL OR tl.taskDate <= :to)
        ORDER BY tl.taskDate ASC
    """)
    List<TaskLog> findForExport(@Param("internId") UUID internId,
                                @Param("arm")      ArmType arm,
                                @Param("from")     LocalDate from,
                                @Param("to")       LocalDate to);

    /**
     * Duplicate-submission guard: does a log already exist for this intern on this date?
     */
    boolean existsByIntern_IdAndTaskDate(UUID internId, LocalDate taskDate);
}
