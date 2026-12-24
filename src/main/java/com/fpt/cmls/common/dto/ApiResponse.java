package com.fpt.cmls.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fpt.cmls.common.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private String code;
    private String message;
    private T data;
    private Map<String, String> fieldErrors;
    private Instant timestamp;
    private String path;

    public static <T> ApiResponse<T> ok(T data) {
        return ok(data, "Thành công");
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .code("SUCCESS")
                .message(message)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    public static ApiResponse<Void> okMessage(String message) {
        return ApiResponse.<Void>builder()
                .success(true)
                .code("SUCCESS")
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message, String path) {
        return error(errorCode, message, null, path);
    }

    public static <T> ApiResponse<T> error(
            ErrorCode errorCode,
            String message,
            Map<String, String> fieldErrors,
            String path
    ) {
        return ApiResponse.<T>builder()
                .success(false)
                .code(errorCode.getCode())
                .message(message != null && !message.isBlank() ? message : errorCode.getDefaultMessage())
                .fieldErrors(fieldErrors != null && !fieldErrors.isEmpty() ? fieldErrors : null)
                .timestamp(Instant.now())
                .path(path)
                .build();
    }
}
