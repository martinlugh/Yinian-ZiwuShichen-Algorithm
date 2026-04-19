package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.BaselineEligibilityLevelEnum;
import com.yinian.ziwushichen.common.enums.BaselineTypeEnum;
import com.yinian.ziwushichen.common.enums.ConfidenceLevelEnum;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 基线健康过滤服务输出结果
 * 描述一个时辰片段是否适合纳入基线以及可贡献的基线类型
 */
@Data
@Builder
public class BaselineFilterResult {

    /** 候选合格等级 */
    private BaselineEligibilityLevelEnum baselineEligibilityLevel;

    /**
     * 基线健康综合得分（0-100）
     * 由生理稳定性、自主神经状态、活动干扰、时辰合理性四维度加权计算
     */
    private double baselineHealthScore;

    /** 过滤拒绝原因列表（INELIGIBLE或LOW_QUALITY时填写，中文描述）*/
    private List<String> baselineRejectReasons;

    /**
     * 该片段可贡献的基线类型
     * HIGH_QUALITY → PERSONAL_HEALTHY
     * ELIGIBLE     → PERSONAL_STABLE
     * LOW_QUALITY/INELIGIBLE → null（不参与任何个人基线）
     */
    private BaselineTypeEnum baselineTypeUsed;

    /** 该片段的置信度等级（由数据完整度和质量决定）*/
    private ConfidenceLevelEnum confidenceLevel;

    // ===== 各维度分项得分（用于透明度和调试）=====
    /** 生理稳定性得分（0-100）*/
    private double physiologicalStabilityScore;
    /** 自主神经/恢复状态得分（0-100）*/
    private double autonomicRecoveryScore;
    /** 活动干扰得分（0-100，100=无干扰）*/
    private double activityInterferenceScore;
    /** 时辰合理性得分（0-100，特定时辰生理期望值匹配程度）*/
    private double timeslotReasonablenessScore;
}
