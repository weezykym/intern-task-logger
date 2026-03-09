package ke.go.parliament.internlog.common;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Uniform API response envelope.
 * Every endpoint returns this shape so the frontend has a predictable contract.
 *
 * Success:  { "success": true,  "data": {...},  "message": null }
 * Error:    { "success": false, "data": null,   "message": "What went wrong" }
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        String message
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, null, message);
    }
}
