package com.yinian.ziwushichen.common.enums;

import lombok.Getter;

/**
 * 评估置信度等级枚举
 * 表示当前时辰评估结果的可信程度，受数据完整性、基线质量和信号质量影响
 */
@Getter
public enum ConfidenceLevelEnum {

    /** 极低置信度（<40分）：数据严重不足或质量极差，结果仅供参考 */
    VERY_LOW("极低", 0, 40, "数据严重不足，评估结果可靠性极低"),

    /** 低置信度（40-60分）：数据量或质量有明显缺陷，结果需谨慎参考 */
    LOW("低", 40, 60, "数据存在明显缺失，评估结果需谨慎"),

    /** 中等置信度（60-80分）：数据基本完整，可作为参考但仍有一定不确定性 */
    MEDIUM("中等", 60, 80, "数据基本完整，评估结果可作参考"),

    /** 高置信度（80-95分）：数据完整，基线质量良好，评估结果可信 */
    HIGH("高", 80, 95, "数据完整，基线质量良好，评估结果可信"),

    /** 极高置信度（>=95分）：数据全面，个人基线充足，评估结果高度可信 */
    VERY_HIGH("极高", 95, 100, "数据全面，个人化基线完善，评估结果高度可信");

    /** 中文显示名称 */
    private final String displayName;
    /** 置信度分数下限（含）*/
    private final int minScore;
    /** 置信度分数上限（不含，VERY_HIGH例外含100）*/
    private final int maxScore;
    /** 等级说明 */
    private final String description;

    ConfidenceLevelEnum(String displayName, int minScore, int maxScore, String description) {
        this.displayName = displayName;
        this.minScore    = minScore;
        this.maxScore    = maxScore;
        this.description = description;
    }

    /**
     * 根据置信度分数值获取对应等级
     *
     * @param score 置信度分数（0-100）
     * @return 对应的置信度等级
     */
    public static ConfidenceLevelEnum fromScore(double score) {
        if (score >= 95) return VERY_HIGH;
        if (score >= 80) return HIGH;
        if (score >= 60) return MEDIUM;
        if (score >= 40) return LOW;
        return VERY_LOW;
    }
}
