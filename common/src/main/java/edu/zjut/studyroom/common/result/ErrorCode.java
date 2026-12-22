package edu.zjut.studyroom.common.result;

import lombok.Getter;

@Getter
public enum ErrorCode {
    SUCCESS(0, "ok"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或 token 无效"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "资源冲突"),
    CREDIT_BANNED(1001, "信誉分不足，禁止预约"),
    RESERVATION_STATE_ERROR(2001, "预约状态不允许该操作"),
    LOCATION_INVALID(2002, "定位失败或精度不足"),
    INTERNAL(500, "系统异常");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}