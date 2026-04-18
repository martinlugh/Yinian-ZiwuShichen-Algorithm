package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.entity.UserMeridianBaseline;

import java.time.LocalDate;

/**
 * 子午时辰个人基线构建服务接口
 *
 * 构建优先级：
 *   1. PERSONAL_HEALTHY（需要 >= 5 天 HIGH_QUALITY 候选，30天内）
 *   2. PERSONAL_STABLE （需要 >= 3 天 ELIGIBLE 候选，14天内）
 *   3. GENERAL_REFERENCE（兜底，始终可用，不依赖个人历史数据）
 *
 * 业务约束：
 *   - 候选数据必须属于同一时辰（时辰隔离）
 *   - 基线为加权均值，非简单平均
 *   - 构建后更新 meridian_model_progress
 */
public interface MeridianBaselineBuildService {

    /**
     * 为指定用户、指定时辰尝试构建或刷新个人基线
     * 内部按优先级决策：先尝试 PERSONAL_HEALTHY，再 PERSONAL_STABLE，最后 GENERAL_REFERENCE
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 目标时辰
     * @param buildDate        构建触发日期（通常为今日）
     * @return 构建成功的基线记录（新建或刷新）
     */
    UserMeridianBaseline buildOrRefreshBaseline(Long userId, MeridianTimeSlotEnum meridianTimeSlot,
                                                LocalDate buildDate);

    /**
     * 为指定用户的所有 12 个时辰触发基线构建（全量刷新，通常由定时任务调用）
     *
     * @param userId    用户ID
     * @param buildDate 构建日期
     */
    void buildAllSlotsForUser(Long userId, LocalDate buildDate);
}
