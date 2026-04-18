package com.yinian.ziwushichen.common.enums;

import lombok.Getter;

/**
 * 基线类型枚举
 * 定义系统支持的三种基线参考类型，优先级由低到高
 * 评估时优先使用更高优先级的基线，降级规则在服务层实现
 */
@Getter
public enum BaselineTypeEnum {

    /**
     * 通用参考基线（最低优先级）
     * 来源：医学文献或群体统计数据
     * 适用：用户无任何个人历史数据时的兜底基线
     */
    GENERAL_REFERENCE("通用参考基线", 1, "基于医学参考值或群体统计，无个性化"),

    /**
     * 个人健康基线（中等优先级）
     * 来源：用户历史上健康状态良好时段的数据
     * 适用：有足量个人健康数据后替换通用基线
     */
    PERSONAL_HEALTHY("个人健康基线", 2, "基于用户个人历史健康数据，具有个性化参考价值"),

    /**
     * 个人稳定基线（最高优先级）
     * 来源：用户最近连续稳定时段的数据（含亚健康稳定期）
     * 适用：追踪用户近期动态变化，反映当前身体稳态
     */
    PERSONAL_STABLE("个人稳定基线", 3, "基于用户近期连续稳定数据，反映当前稳态");

    /** 中文显示名称 */
    private final String displayName;
    /** 优先级（数值越大优先级越高）*/
    private final int priority;
    /** 基线说明 */
    private final String description;

    BaselineTypeEnum(String displayName, int priority, String description) {
        this.displayName = displayName;
        this.priority    = priority;
        this.description = description;
    }

    /**
     * 判断当前基线类型是否优于目标类型
     *
     * @param other 对比的基线类型
     * @return 是否优先级更高
     */
    public boolean hasPriorityOver(BaselineTypeEnum other) {
        return this.priority > other.priority;
    }
}
