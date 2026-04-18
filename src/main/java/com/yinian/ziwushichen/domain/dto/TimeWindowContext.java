package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 时辰时间窗口上下文
 * 由 MeridianTimeEngine 计算生成，描述当前评估使用的时间窗口范围
 * 窗口策略：时辰内满30分钟前使用累积窗口，满30分钟后使用滑动窗口
 */
@Data
@Builder
public class TimeWindowContext {

    /** 触发评估的原始采集时间 */
    private LocalDateTime measureTime;

    /** 所属时辰 */
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 时辰标准开始时间（精确到分钟，子时特殊处理跨午夜） */
    private LocalDateTime slotStart;

    /** 时辰标准结束时间 */
    private LocalDateTime slotEnd;

    /** 本次评估窗口起始时间（已裁剪至 slotStart 内，不得早于 slotStart）*/
    private LocalDateTime windowStart;

    /** 本次评估窗口结束时间（等于 measureTime）*/
    private LocalDateTime windowEnd;

    /**
     * 窗口类型
     * CUMULATIVE：累积窗口（从时辰开始到当前，用于时辰内前30分钟）
     * SLIDING：滑动窗口（固定30分钟向前滑动，严格裁剪在时辰内）
     */
    private String windowType;

    /** 从时辰开始到 measureTime 的已过分钟数 */
    private long elapsedMinutesFromSlotStart;

    /** 当前评估窗口的有效分钟数（windowEnd - windowStart）*/
    private long accumulatedWindowMinutes;

    /**
     * 是否已达到最小有效窗口（默认5分钟）
     * false 时应返回 DATA_INSUFFICIENT
     */
    private boolean minimumWindowReached;

    /**
     * 是否处于时辰末尾汇总触发区（距时辰结束 <= 阈值分钟）
     * 用于触发时辰结束后的 MeridianTimeslotSummary 生成
     */
    private boolean nearSlotEnd;

    /**
     * 巳时（SI）专用：是否已完全跳过前30分钟隔离期
     * 巳时09:00-11:00，09:00-09:30数据不得使用
     */
    private boolean siSlotIsolationCleared;
}
