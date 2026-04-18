package com.yinian.ziwushichen.common.enums;

import lombok.Getter;

/**
 * 基线候选片段合格等级枚举
 * 评估某段历史数据是否适合纳入个人基线计算，及其贡献权重
 */
@Getter
public enum BaselineEligibilityLevelEnum {

    /** 不合格：数据存在严重缺失、运动伪差或异常事件，不得纳入基线 */
    INELIGIBLE("不合格", 0, 0.0, "数据质量不达标，排除出基线候选池"),

    /** 低质量合格：数据可用但存在轻微问题，以低权重纳入基线 */
    LOW_QUALITY("低质量合格", 1, 0.3, "数据存在轻微问题，低权重纳入基线"),

    /** 合格：数据完整，场景适宜，正常权重纳入基线 */
    ELIGIBLE("合格", 2, 0.7, "数据质量良好，标准权重纳入基线"),

    /** 优质合格：数据完整、情绪稳定、场景为静息或睡眠，高权重纳入基线 */
    HIGH_QUALITY("优质合格", 3, 1.0, "数据质量优秀，全权重纳入基线");

    /** 中文显示名称 */
    private final String displayName;
    /** 等级分值（用于排序和比较）*/
    private final int level;
    /** 基线计算权重（0.0-1.0）*/
    private final double weight;
    /** 等级说明 */
    private final String description;

    BaselineEligibilityLevelEnum(String displayName, int level, double weight, String description) {
        this.displayName = displayName;
        this.level       = level;
        this.weight      = weight;
        this.description = description;
    }

    /**
     * 判断是否可以纳入基线候选池
     *
     * @return 是否合格
     */
    public boolean isEligible() {
        return this != INELIGIBLE;
    }
}
