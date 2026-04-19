package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 健康色彩决策服务输出
 * 包含最终颜色状态、变化原因及主驱动因素
 */
@Data
@Builder
public class ColorDecisionResult {

    /** 最终健康色彩状态（经过防抖/迟滞处理后的结果）*/
    private HealthColorStatusEnum healthColorStatus;

    /**
     * 颜色变化原因（仅当颜色相较上次发生变化时有值）
     * 无变化或首次评估时为 null
     */
    private String colorChangeReason;

    /**
     * 本次驱动颜色判断的主要因素（中文，最多 5 条）
     * 直接来源于 ScoringResult.mainDrivers，颜色决策服务不增加新条目
     */
    private List<String> mainDrivers;

    /**
     * 颜色是否被迟滞逻辑锁定（即本次计算出的颜色比当前更好，
     * 但尚未满足"连续 N 次"的降级条件，仍保持当前颜色）
     * 供调试和透明度使用，不对前端展示
     */
    private boolean hysteresisLocked;
}
