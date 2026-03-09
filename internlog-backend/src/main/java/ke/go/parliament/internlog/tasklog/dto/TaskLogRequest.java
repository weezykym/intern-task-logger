package ke.go.parliament.internlog.tasklog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Request body for:
 *   POST /api/tasks          — submit a new task log
 *   PUT  /api/tasks/{id}     — update within the 48-hour window
 */
public record TaskLogRequest(

        @NotNull(message = "Task date is required")
        @PastOrPresent(message = "Task date cannot be in the future")
        LocalDate taskDate,

        @NotBlank(message = "Task description is required")
        @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
        String taskDescription,

        @Size(max = 255, message = "Collaborated with field must be 255 characters or fewer")
        String collaboratedWith
) {}
