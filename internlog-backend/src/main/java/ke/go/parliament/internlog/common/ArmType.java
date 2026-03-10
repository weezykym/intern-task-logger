package ke.go.parliament.internlog.common;

/**
 * Parliamentary arm — the tenant discriminator.
 * Every user and every task log is permanently bound to one arm.
 * No cross-arm data access is permitted anywhere in the system.
 */

public enum ArmType {
    SENATE,
    NATIONAL_ASSEMBLY,
    JOINT_PARLIAMENTARY_SERVICE
}
