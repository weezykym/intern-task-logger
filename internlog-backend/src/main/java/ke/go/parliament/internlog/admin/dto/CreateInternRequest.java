package ke.go.parliament.internlog.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request body for POST /api/admin/interns
 * Admin creates intern accounts within their own arm.
 * The arm is NOT in this request — it comes from the admin's JWT.
 */
public record CreateInternRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 150, message = "Name must be 150 characters or fewer")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        String password,

        @NotBlank(message = "Department is required")
        @Size(max = 150)
        String department,

        UUID supervisorId   // optional; defaults to the creating admin if null
) {}
