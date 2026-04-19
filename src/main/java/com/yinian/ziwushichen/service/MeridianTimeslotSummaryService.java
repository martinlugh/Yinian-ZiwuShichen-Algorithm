package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;

import java.time.LocalDateTime;

/**
 * 时辰汇总服务接口
 * 在检测到时辰切换时，对刚结束的时辰进行完整评估汇总并持久化
 * 示例：进入巳时（09:00）→ 汇总辰时（07:00-09:00）的所有实时评估结果
 */
public interface MeridianTimeslotSummaryService {

    /**
     * 检测时辰切换并触发上一时辰的汇总
     * 在每次实时评估结束后调用；若上一时辰的汇总已存在则跳过
     *
     * @param userId       用户ID
     * @param currentSlot  本次评估所在时辰（当前时辰）
     * @param measureTime  本次评估的采集时间
     */
    void checkAndSummarize(Long userId, MeridianTimeSlotEnum currentSlot, LocalDateTime measureTime);
}
