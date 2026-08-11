package com.tranyu.ltc.foundation.api;

import java.time.Instant;

public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        String requestId,
        Instant timestamp) {

    public static <T> ApiResponse<T> success(T data, String requestId) {
        return new ApiResponse<>(true, "OK", "操作成功", data, requestId, Instant.now());
    }

    public static ApiResponse<Void> failure(String code, String message, String requestId) {
        return new ApiResponse<>(false, code, message, null, requestId, Instant.now());
    }
}
