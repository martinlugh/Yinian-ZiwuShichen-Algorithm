package com.yinian.ziwushichen.common.enums;

import lombok.Getter;

/**
 * 健康色彩状态枚举
 * 用于子午时辰评估结果的颜色标记，非医疗诊断
 */
@Getter
public enum HealthColorStatusEnum {

    /** 数据不足，无法完成本时辰评估 */
    DATA_INSUFFICIENT("数据不足", "gray", "当前时辰采集数据点不足，无法生成有效评估结果"),

    /** 健康状态（绿色）：各项指标在当前时辰基线范围内 */
    HEALTHY("健康", "green", "当前时辰各项生理指标平衡，身体状态良好"),

    /** 亚健康状态（黄色）：部分指标偏离基线，需关注 */
    SUB_HEALTH("亚健康", "yellow", "当前时辰部分指标出现轻度偏离，建议适当调整作息"),

    /** 失衡预警状态（红色）：多项指标明显偏离，非诊断，仅提示关注 */
    IMBALANCE_ALERT("失衡预警", "red", "当前时辰多项指标偏离明显，建议关注身体状态，如持续请就医");

    /** 中文显示名称 */
    private final String displayName;
    /** 颜色标识（用于前端渲染）*/
    private final String colorCode;
    /** 状态描述 */
    private final String description;

    HealthColorStatusEnum(String displayName, String colorCode, String description) {
        this.displayName = displayName;
        this.colorCode   = colorCode;
        this.description = description;
    }

    /**
     * 判断是否为预警状态（可用于触发通知）
     *
     * @return 是否处于失衡预警
     */
    public boolean isAlert() {
        return this == IMBALANCE_ALERT;
    }

    /**
     * 判断是否有有效评估结果（排除数据不足）
     *
     * @return 是否有效
     */
    public boolean isEvaluated() {
        return this != DATA_INSUFFICIENT;
    }
}
