package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.entity.UserMeridianBaseline;
import lombok.Builder;
import lombok.Data;

/**
 * 摘要文本生成服务输入
 * 汇集评分结果、颜色决策结果和上下文，供文本生成服务产出三段文字
 */
@Data
@Builder
public class TextSummaryInput {

    /** 所属时辰 */
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 最终健康色彩状态 */
    private HealthColorStatusEnum healthColorStatus;

    /** 评分结果（含各维度分值和驱动因素）*/
    private ScoringResult scoringResult;

    /** 颜色决策结果（含颜色变化原因）*/
    private ColorDecisionResult colorDecisionResult;

    /** 窗口聚合数据（用于在摘要中引用具体数值）*/
    private WindowAggregateData windowData;

    /** 活动场景识别结果 */
    private ActivitySceneResult activitySceneResult;

    /** 本次使用的基线（可为 null）*/
    private UserMeridianBaseline baseline;

    /**
     * 是否为时辰汇总模式
     * true = 生成时辰结束后的完整汇总文本
     * false = 生成实时单点评估的简短文本
     */
    private boolean timeslotSummaryMode;
}
