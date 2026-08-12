package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;

/**
 * Generic API response wrapper for simple success/error responses.
 */
public class ApiResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("detail")
    private String detail;

    @SerializedName("error")
    private String error;

    @SerializedName("error_code")
    private String errorCode;

    // ============ Getters ============

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        // Try message first, then detail (FastAPI uses "detail" for errors)
        if (message != null && !message.isEmpty()) {
            return message;
        }
        if (detail != null && !detail.isEmpty()) {
            return detail;
        }
        return "";
    }

    public String getDetail() {
        return detail;
    }

    public String getError() {
        if (error != null && !error.isEmpty()) {
            return error;
        }
        // If no explicit error, but we have detail and not success
        if (!success && detail != null && !detail.isEmpty()) {
            return detail;
        }
        return "";
    }

    public String getErrorCode() {
        return errorCode;
    }

    public boolean hasError() {
        return !success || (error != null && !error.isEmpty());
    }

    public String getDisplayMessage() {
        if (hasError()) {
            return getError();
        }
        return getMessage();
    }

    // ============ Static Builders ============

    public static ApiResponse success(String message) {
        ApiResponse response = new ApiResponse();
        response.success = true;
        response.message = message;
        return response;
    }

    public static ApiResponse error(String error) {
        ApiResponse response = new ApiResponse();
        response.success = false;
        response.error = error;
        return response;
    }

    public static ApiResponse error(String error, String errorCode) {
        ApiResponse response = new ApiResponse();
        response.success = false;
        response.error = error;
        response.errorCode = errorCode;
        return response;
    }

    @Override
    public String toString() {
        return "ApiResponse{" +
                "success=" + success +
                ", message='" + getMessage() + '\'' +
                ", error='" + getError() + '\'' +
                '}';
    }
}
