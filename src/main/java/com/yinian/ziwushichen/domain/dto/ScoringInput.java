package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.domain.entity.UserMeridianBaseline;
import com.yinian.ziwushichen.domain.vo.SlotRuleConfigVO;
import lombok.Builder;
import lombok.Data;

/**
 * 评分服务输入
 * 将窗口聚合数据、基线、场景识别结果、时辰引擎上下文打包传入评分服务
 * 评分服务为纯计算层，不发起任何数据库查询
 */
@Data
@Builder
public class ScoringInput {

    /** 窗口聚合统计数据 */
    private WindowAggregateData windowData;

    /** 本次评估使用的基线（可为 null，此时使用通用参考阈值）*/
    private UserMeridianBaseline baseline;

    /** 活动场景识别结果 */
    private ActivitySceneResult activitySceneResult;

    /** 时辰时间窗口上下文（包含时辰、窗口时长、隔离状态等）*/
    private TimeWindowContext timeWindowContext;

    /** 当前时辰的规则配置（权重、预警阈值）*/
    private SlotRuleConfigVO slotRuleConfig;
}
