package com.drumlink.common.exception;

public enum ErrorCode {

    INVALID_INPUT_VALUE(400, "COMMON_001", "Invalid input value"),
    UNAUTHORIZED(401, "COMMON_002", "Authentication is required"),
    FORBIDDEN(403, "COMMON_003", "Access is denied"),
    NOT_FOUND(404, "COMMON_004", "Resource not found"),
    METHOD_NOT_ALLOWED(405, "COMMON_005", "HTTP method is not allowed"),
    CONFLICT(409, "COMMON_006", "Resource conflict"),
    INTERNAL_SERVER_ERROR(500, "COMMON_999", "Internal server error");

    private final int status;
    private final String code;
    private final String defaultMessage;

    ErrorCode(int status, String code, String defaultMessage) {
        this.status = status;
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
