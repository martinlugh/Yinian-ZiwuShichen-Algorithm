package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 健康色彩决策服务输入
 * 包含当前评分结果、窗口状态、前置颜色历史（用于防抖/迟滞计算）
 */
@Data
@Builder
public class ColorDecisionInput {

    /** 本次评分结果（包含所有子评分和严重异常标记）*/
    private ScoringResult scoringResult;

    /** 所属时辰 */
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 是否已满足最小有效窗口（false 时直接返回 DATA_INSUFFICIENT）*/
    private boolean minimumWindowReached;

    /** 巳时专用：是否已跳过前 30 分钟隔离期（false 时同样触发 DATA_INSUFFICIENT）*/
    private boolean siSlotIsolationCleared;

    /**
     * 上一次评估的颜色状态
     * 为 null 表示本时辰内第一次评估，此时无需防抖处理
     */
    private HealthColorStatusEnum previousColorStatus;

    /**
     * 本时辰内近期颜色历史（最多 5 条，按时间从旧到新排列）
     * 用于判断颜色是否可以"降级"（变好），实现迟滞效果
     */
    private List<HealthColorStatusEnum> recentColors;
}
