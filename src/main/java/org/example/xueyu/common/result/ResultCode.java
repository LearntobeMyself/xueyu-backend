package org.example.xueyu.common.result;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 通用状态码枚举
 */
@Schema(description = "通用状态码枚举")
public enum ResultCode {
    
    @Schema(description = "操作成功")
    SUCCESS(200, "操作成功"),
    
    @Schema(description = "请求参数错误")
    BAD_REQUEST(400, "请求参数错误"),
    
    @Schema(description = "未授权（Token缺失/无效/过期）")
    UNAUTHORIZED(401, "未授权"),
    
    @Schema(description = "权限不足")
    FORBIDDEN(403, "权限不足"),
    
    @Schema(description = "资源不存在")
    NOT_FOUND(404, "资源不存在"),
    
    @Schema(description = "业务冲突（如预约冲突）")
    CONFLICT(409, "业务冲突"),
    
    @Schema(description = "资源被锁定")
    LOCKED(423, "资源被锁定"),
    
    @Schema(description = "服务器内部错误")
    INTERNAL_SERVER_ERROR(500, "服务器内部错误"),
    
    @Schema(description = "用户不存在")
    USER_NOT_FOUND(404, "用户不存在"),
    
    @Schema(description = "业务错误")
    BUSINESS_ERROR(400, "业务错误"),
    
    // ==================== 预约相关错误码 ====================//
    
    @Schema(description = "预约不存在")
    RESERVATION_NOT_FOUND(404, "预约不存在"),
    
    @Schema(description = "业务冲突（如预约冲突）")
    BUSINESS_CONFLICT(409, "业务冲突"),
    
    @Schema(description = "无效参数")
    INVALID_PARAM(400, "无效参数"),
    
    @Schema(description = "系统错误")
    SYSTEM_ERROR(500, "系统错误"),

    // 自习室与座位错误
    @Schema(description = "自习室不存在")
    ROOM_NOT_FOUND(404, "自习室不存在"),

    @Schema(description = "座位不存在")
    SEAT_NOT_FOUND(404, "座位不存在"),

    // 签到错误
    @Schema(description = "仅允许未开始状态的预约签到")
    CHECKIN_STATUS_ERROR(409, "仅允许未开始状态的预约签到"),
    
    @Schema(description = "当前时间不在预约时间范围内")
    CHECKIN_TIME_ERROR(400, "当前时间不在预约时间范围内"),
    
    @Schema(description = "只有预约发起人可以签到")
    CHECKIN_AUTH_ERROR(403, "只有预约发起人可以签到"),
    
    @Schema(description = "该预约已签到，不可重复签到")
    CHECKIN_REPEAT_ERROR(409, "该预约已签到，不可重复签到"),
    
    // 签退错误
    @Schema(description = "仅允许进行中状态的预约签退")
    CHECKOUT_STATUS_ERROR(409, "仅允许进行中状态的预约签退"),
    
    @Schema(description = "超过签退宽限期")
    CHECKOUT_TIME_ERROR(400, "超过签退宽限期"),
    
    @Schema(description = "只有预约发起人可以签退")
    CHECKOUT_AUTH_ERROR(403, "只有预约发起人可以签退"),
    
    @Schema(description = "必须先签到才能签退")
    CHECKOUT_DEPENDENCY_ERROR(409, "必须先签到才能签退");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    /**
     * 根据状态码获取枚举
     */
    public static ResultCode getByCode(Integer code) {
        for (ResultCode resultCode : ResultCode.values()) {
            if (resultCode.getCode().equals(code)) {
                return resultCode;
            }
        }
        return null;
    }

    /**
     * 判断状态码是否成功
     */
    public static boolean isSuccess(Integer code) {
        return code != null && code == 200;
    }

    /**
     * 判断状态码是否失败
     */
    public static boolean isError(Integer code) {
        return code != null && code >= 400;
    }
}
