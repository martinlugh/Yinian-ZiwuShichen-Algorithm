package com.yinian.ziwushichen.common.exception;

import lombok.Getter;

/**
 * 业务异常基类
 * 所有可预期的业务逻辑错误均抛出此异常，由全局异常处理器统一处理
 */
@Getter
public class BusinessException extends RuntimeException {

    /** 错误码 */
    private final int code;
    /** 错误消息 */
    private final String message;

    /**
     * 通过ErrorCode构造业务异常
     *
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code    = errorCode.getCode();
        this.message = errorCode.getMessage();
    }

    /**
     * 通过ErrorCode和自定义消息构造业务异常
     *
     * @param errorCode      错误码枚举
     * @param customMessage  自定义错误描述（追加到errorCode默认消息后）
     */
    public BusinessException(ErrorCode errorCode, String customMessage) {
        super(errorCode.getMessage() + "：" + customMessage);
        this.code    = errorCode.getCode();
        this.message = errorCode.getMessage() + "：" + customMessage;
    }

    /**
     * 通过自定义状态码和消息构造业务异常
     *
     * @param code    自定义状态码
     * @param message 自定义消息
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code    = code;
        this.message = message;
    }
}
