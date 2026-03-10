package ke.go.parliament.internlog.tasklog;

import jakarta.persistence.*;
import ke.go.parliament.internlog.common.ArmType;
import ke.go.parliament.internlog.user.User;
import lombok.*;
//import org.hibernate.annotations.JdbcType;
//import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * One task log = one day's work summary submitted by an intern.
 *
 * Edit-lock rules (enforced here + in TaskLogService):
 *   - lockedAt != null  → permanently locked (admin override)
 *   - createdAt is older than 48h → locked by time rule
 *   - Otherwise → editable
 *
 * arm is denormalised from the intern's user record so every query
 * can filter by tenant without joining to users.
 */
@Entity
@Table(
    name = "task_logs",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_intern_task_date",
        columnNames = {"intern_id", "task_date"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * The intern who submitted this log.
     * Deletion of the intern cascades to delete their logs.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "intern_id", nullable = false)
    private User intern;

    /**
     * Tenant discriminator — copied from intern.arm at submission time.
     * Denormalised for fast, join-free tenant filtering.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ArmType")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.NAMED_ENUM)
    private ArmType arm;

    /** The date the work was actually performed (not the submission date) */
    @Column(name = "task_date", nullable = false)
    private LocalDate taskDate;

    @Column(name = "task_description", nullable = false, columnDefinition = "TEXT")
    private String taskDescription;

    /** Optional: other people the intern worked with */
    @Column(name = "collaborated_with", length = 255)
    private String collaboratedWith;

    /**
     * Manual admin lock. When set, overrides the 48-hour rule.
     * NULL = rely on time-based rule only.
     */
    @Column(name = "locked_at")
    private Instant lockedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    // ── Business logic ─────────────────────────────────────────

    /**
     * Returns true if the intern can still edit this log.
     * Called by TaskLogService before any update operation.
     */
    public boolean isEditable() {
        if (lockedAt != null) return false;
        return createdAt.isAfter(Instant.now().minus(48, ChronoUnit.HOURS));
    }
}
