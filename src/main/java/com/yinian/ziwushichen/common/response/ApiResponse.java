package com.yinian.ziwushichen.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 统一API响应包装器
 * 所有接口均返回此结构，业务数据放入data字段
 *
 * @param <T> 业务数据类型
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> implements Serializable {

    /** 响应状态码，200=成功 */
    private int code;
    /** 响应消息 */
    private String message;
    /** 业务数据 */
    private T data;
    /** 响应时间戳 */
    private LocalDateTime timestamp;
    /** 请求追踪ID（可选，便于日志追踪）*/
    private String traceId;

    private ApiResponse() {
        this.timestamp = LocalDateTime.now();
    }

    /**
     * 成功响应（无数据）
     */
    public static <T> ApiResponse<T> success() {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.setCode(ResponseCode.SUCCESS.getCode());
        resp.setMessage(ResponseCode.SUCCESS.getMessage());
        return resp;
    }

    /**
     * 成功响应（带数据）
     *
     * @param data 业务数据
     */
    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.setCode(ResponseCode.SUCCESS.getCode());
        resp.setMessage(ResponseCode.SUCCESS.getMessage());
        resp.setData(data);
        return resp;
    }

    /**
     * 成功响应（带数据和自定义消息）
     *
     * @param data    业务数据
     * @param message 自定义消息
     */
    public static <T> ApiResponse<T> success(T data, String message) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.setCode(ResponseCode.SUCCESS.getCode());
        resp.setMessage(message);
        resp.setData(data);
        return resp;
    }

    /**
     * 失败响应（使用ResponseCode）
     *
     * @param responseCode 错误码枚举
     */
    public static <T> ApiResponse<T> fail(ResponseCode responseCode) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.setCode(responseCode.getCode());
        resp.setMessage(responseCode.getMessage());
        return resp;
    }

    /**
     * 失败响应（自定义状态码和消息）
     *
     * @param code    状态码
     * @param message 错误消息
     */
    public static <T> ApiResponse<T> fail(int code, String message) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.setCode(code);
        resp.setMessage(message);
        return resp;
    }

    /**
     * 响应码枚举，内嵌在ApiResponse中便于统一管理
     */
    @lombok.Getter
    public enum ResponseCode {
        SUCCESS(200, "操作成功"),
        BAD_REQUEST(400, "请求参数错误"),
        UNAUTHORIZED(401, "未授权"),
        FORBIDDEN(403, "无访问权限"),
        NOT_FOUND(404, "资源不存在"),
        BUSINESS_ERROR(422, "业务处理失败"),
        INTERNAL_ERROR(500, "服务器内部错误"),
        DATA_INSUFFICIENT(4001, "数据不足，无法完成评估"),
        TIMESLOT_MISMATCH(4002, "数据时间不属于当前时辰");

        private final int code;
        private final String message;

        ResponseCode(int code, String message) {
            this.code    = code;
            this.message = message;
        }
    }
}
