package com.yinian.ziwushichen.common.exception;

import lombok.Getter;

/**
 * 业务错误码枚举
 * 按模块分段管理，便于问题定位
 * 1xxx=通用，2xxx=时辰评估，3xxx=基线，4xxx=设备数据
 */
@Getter
public enum ErrorCode {

    // ===== 通用错误 1000-1999 =====
    PARAM_INVALID(1001, "请求参数不合法"),
    PARAM_MISSING(1002, "必要参数缺失"),
    USER_NOT_FOUND(1003, "用户不存在"),
    OPERATION_FAILED(1004, "操作失败，请稍后重试"),

    // ===== 时辰评估 2000-2999 =====
    TIMESLOT_ISOLATION_VIOLATION(2001, "违反时辰数据隔离规则，数据时间不属于当前时辰"),
    SI_SLOT_PRE_WINDOW_VIOLATION(2002, "巳时评估：不得使用08:30-09:00的辰时数据"),
    DATA_POINTS_INSUFFICIENT(2003, "当前时辰有效数据点不足，无法完成评估"),
    EVAL_SCORE_CALC_FAILED(2004, "评估评分计算异常"),
    MERIDIAN_WINDOW_NOT_FOUND(2005, "时辰窗口快照记录不存在"),

    // ===== 基线管理 3000-3999 =====
    BASELINE_NOT_READY(3001, "个人基线尚未建立，当前使用通用参考基线"),
    BASELINE_CANDIDATE_INELIGIBLE(3002, "该时段数据不满足基线候选条件"),
    BASELINE_BUILD_FAILED(3003, "基线构建失败"),
    BASELINE_DATA_EXPIRED(3004, "基线数据已过期，需要重新构建"),

    // ===== 设备数据 4000-4999 =====
    DEVICE_DATA_INVALID(4001, "设备上传数据格式或范围异常"),
    SPO2_OUT_OF_RANGE(4002, "血氧饱和度数值超出有效范围（0-100）"),
    HEART_RATE_OUT_OF_RANGE(4003, "心率数值超出有效范围（20-300 bpm）"),
    RR_INTERVALS_INVALID(4004, "RR间期数据无效或列表为空"),
    MEASURE_TIME_FUTURE(4005, "采集时间不能晚于当前时间");

    /** 错误码 */
    private final int code;
    /** 错误描述 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code    = code;
        this.message = message;
    }
}
