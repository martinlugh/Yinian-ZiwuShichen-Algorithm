package com.yinian.ziwushichen.engine;

import com.yinian.ziwushichen.common.constants.MeridianConstants;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.common.exception.BusinessException;
import com.yinian.ziwushichen.common.exception.ErrorCode;
import com.yinian.ziwushichen.domain.dto.TimeWindowContext;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 子午时辰时间引擎
 * 负责所有与时辰时间边界、评估窗口计算相关的业务逻辑
 *
 * 窗口策略：
 *   - 进入时辰后 0 ~ 29 分钟：使用累积窗口 [slotStart, measureTime]
 *   - 进入时辰后 >= 30 分钟：使用滑动窗口 [measureTime-30min, measureTime]，窗口起始不早于 slotStart
 *
 * 时辰隔离规则（硬约束）：
 *   - 任意时辰数据不得跨时辰使用
 *   - 巳时（09:00-11:00）：09:00-09:30 内的数据不得纳入巳时评估（前30分钟隔离期）
 */
@Component
public class MeridianTimeEngine {

    /** 滑动窗口切换阈值：进入时辰满此分钟数后切换为滑动窗口 */
    private static final long WINDOW_SWITCH_MINUTES = 30L;

    /** 滑动窗口固定长度（分钟）*/
    private static final long SLIDING_WINDOW_MINUTES = 30L;

    /** 最小有效窗口（分钟），低于此值返回 minimumWindowReached=false */
    private static final long MIN_EFFECTIVE_WINDOW_MINUTES = 5L;

    /** 时辰末尾汇总触发区阈值（分钟），距时辰结束 <= 此值时 nearSlotEnd=true */
    private static final long NEAR_SLOT_END_THRESHOLD_MINUTES = 10L;

    /**
     * 根据采集时间确定所属时辰
     *
     * @param measureTime 采集时间
     * @return 对应时辰枚举
     * @throws BusinessException 无法归属任何时辰时抛出（理论上不可能，防御性校验）
     */
    public MeridianTimeSlotEnum resolveTimeSlot(LocalDateTime measureTime) {
        MeridianTimeSlotEnum slot = MeridianTimeSlotEnum.fromLocalTime(measureTime.toLocalTime());
        if (slot == null) {
            throw new BusinessException(ErrorCode.TIMESLOT_ISOLATION_VIOLATION,
                    "采集时间 " + measureTime + " 无法归属任何时辰");
        }
        return slot;
    }

    /**
     * 计算指定时辰在给定日期的标准开始时间
     * 子时（ZI）跨午夜特殊处理：
     *   - 23:xx → slotStart = 当日23:00
     *   - 00:xx → slotStart = 前日23:00
     *
     * @param measureTime 采集时间（用于判断子时跨午夜方向）
     * @param slot        所属时辰
     * @return 时辰开始时间
     */
    public LocalDateTime getSlotStart(LocalDateTime measureTime, MeridianTimeSlotEnum slot) {
        LocalDate date = measureTime.toLocalDate();
        if (slot == MeridianTimeSlotEnum.ZI) {
            if (measureTime.getHour() >= 23) {
                return date.atTime(23, 0);
            } else {
                // 00:00-00:59 属于子时，但时辰始于前一天23:00
                return date.minusDays(1).atTime(23, 0);
            }
        }
        return date.atTime(slot.getStartHour(), 0);
    }

    /**
     * 计算指定时辰在给定日期的标准结束时间
     *
     * @param measureTime 采集时间
     * @param slot        所属时辰
     * @return 时辰结束时间
     */
    public LocalDateTime getSlotEnd(LocalDateTime measureTime, MeridianTimeSlotEnum slot) {
        LocalDate date = measureTime.toLocalDate();
        if (slot == MeridianTimeSlotEnum.ZI) {
            if (measureTime.getHour() >= 23) {
                return date.plusDays(1).atTime(1, 0);
            } else {
                return date.atTime(1, 0);
            }
        }
        return date.atTime(slot.getEndHour(), 0);
    }

    /**
     * 构建当前评估时间窗口上下文
     * 包含窗口起止时间、窗口类型、有效分钟数、最小窗口判断等
     *
     * @param measureTime 采集时间
     * @return 时间窗口上下文
     * @throws BusinessException 巳时前30分钟隔离期内抛出
     */
    public TimeWindowContext buildWindowContext(LocalDateTime measureTime) {
        MeridianTimeSlotEnum slot = resolveTimeSlot(measureTime);
        return buildWindowContext(measureTime, slot);
    }

    /**
     * 构建当前评估时间窗口上下文（已知时辰时调用，避免重复解析）
     *
     * @param measureTime 采集时间
     * @param slot        已解析的时辰
     * @return 时间窗口上下文
     */
    public TimeWindowContext buildWindowContext(LocalDateTime measureTime, MeridianTimeSlotEnum slot) {
        LocalDateTime slotStart = getSlotStart(measureTime, slot);
        LocalDateTime slotEnd   = getSlotEnd(measureTime, slot);

        long elapsedMinutes = ChronoUnit.MINUTES.between(slotStart, measureTime);

        // 巳时隔离期校验：09:00-09:30 内的数据不得参与评估
        boolean siIsolationCleared = true;
        if (slot == MeridianTimeSlotEnum.SI) {
            siIsolationCleared = elapsedMinutes >= MeridianConstants.SI_SLOT_ISOLATION_MINUTES;
        }

        // 确定窗口起始时间
        LocalDateTime windowStart;
        String windowType;
        if (elapsedMinutes < WINDOW_SWITCH_MINUTES) {
            // 累积窗口：从时辰开始到当前
            windowStart = slotStart;
            windowType  = "CUMULATIVE";
        } else {
            // 滑动窗口：向前推30分钟，但不早于时辰开始
            LocalDateTime candidateStart = measureTime.minusMinutes(SLIDING_WINDOW_MINUTES);
            windowStart = candidateStart.isBefore(slotStart) ? slotStart : candidateStart;
            windowType  = "SLIDING";
        }

        long windowMinutes = ChronoUnit.MINUTES.between(windowStart, measureTime);
        boolean minWindowReached = windowMinutes >= MIN_EFFECTIVE_WINDOW_MINUTES;

        // 巳时隔离期内强制不满足最小窗口
        if (slot == MeridianTimeSlotEnum.SI && !siIsolationCleared) {
            minWindowReached = false;
        }

        long minutesUntilEnd = ChronoUnit.MINUTES.between(measureTime, slotEnd);
        boolean nearSlotEnd  = minutesUntilEnd >= 0 && minutesUntilEnd <= NEAR_SLOT_END_THRESHOLD_MINUTES;

        return TimeWindowContext.builder()
                .measureTime(measureTime)
                .meridianTimeSlot(slot)
                .slotStart(slotStart)
                .slotEnd(slotEnd)
                .windowStart(windowStart)
                .windowEnd(measureTime)
                .windowType(windowType)
                .elapsedMinutesFromSlotStart(elapsedMinutes)
                .accumulatedWindowMinutes(windowMinutes)
                .minimumWindowReached(minWindowReached)
                .nearSlotEnd(nearSlotEnd)
                .siSlotIsolationCleared(siIsolationCleared)
                .build();
    }

    /**
     * 判断 measureTime 是否属于指定时辰
     * 用于写入原始数据前的时辰归属校验
     *
     * @param measureTime      采集时间
     * @param expectedSlot     期望时辰
     * @return 是否属于该时辰
     */
    public boolean belongsToSlot(LocalDateTime measureTime, MeridianTimeSlotEnum expectedSlot) {
        MeridianTimeSlotEnum actual = MeridianTimeSlotEnum.fromLocalTime(measureTime.toLocalTime());
        return expectedSlot.equals(actual);
    }

    /**
     * 判断当前时刻是否处于时辰结束触发汇总的边界区间内
     *
     * @param measureTime 当前时间
     * @return 是否处于时辰汇总边界区间
     */
    public boolean isNearSlotEnd(LocalDateTime measureTime) {
        MeridianTimeSlotEnum slot = resolveTimeSlot(measureTime);
        LocalDateTime slotEnd     = getSlotEnd(measureTime, slot);
        long minutesUntilEnd      = ChronoUnit.MINUTES.between(measureTime, slotEnd);
        return minutesUntilEnd >= 0 && minutesUntilEnd <= NEAR_SLOT_END_THRESHOLD_MINUTES;
    }

    /**
     * 获取指定时辰内最早可用数据的起始时间
     * 用于构建快照聚合查询的时间边界（考虑巳时隔离期）
     *
     * @param measureTime 时辰内任意时间点（用于确定日期和子时方向）
     * @param slot        时辰
     * @return 该时辰最早可用数据时间
     */
    public LocalDateTime getEarliestAvailableTime(LocalDateTime measureTime, MeridianTimeSlotEnum slot) {
        LocalDateTime slotStart = getSlotStart(measureTime, slot);
        if (slot == MeridianTimeSlotEnum.SI) {
            // 巳时：跳过前30分钟隔离期
            return slotStart.plusMinutes(MeridianConstants.SI_SLOT_ISOLATION_MINUTES);
        }
        return slotStart;
    }
}
