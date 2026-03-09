package ke.go.parliament.internlog.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ke.go.parliament.internlog.common.ArmType;

/**
 * Request body for POST /api/auth/login
 *
 * arm is required — it is the tenant discriminator.
 * The same email can exist in multiple arms; arm scopes the lookup.
 */
public record LoginRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        String password,

        @NotNull(message = "Arm (parliamentary division) is required")
        ArmType arm
) {}
