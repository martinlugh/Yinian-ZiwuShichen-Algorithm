package com.yinian.ziwushichen.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yinian.ziwushichen.domain.entity.UserProfile;
import com.yinian.ziwushichen.mapper.UserProfileMapper;
import com.yinian.ziwushichen.service.MeridianBaselineBuildService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 时辰基线每日重建定时任务
 *
 * 每天凌晨02:30执行，为所有启用用户重建所有12个时辰的个人基线。
 * 重建优先级：PERSONAL_HEALTHY（30天内≥5天高质量）→ PERSONAL_STABLE（14天内≥3天合格）→ GENERAL_REFERENCE（兜底）
 * 单用户异常不中断其他用户的重建流程。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BaselineRebuildScheduler {

    private final MeridianBaselineBuildService baselineBuildService;
    private final UserProfileMapper            userProfileMapper;

    /**
     * 每日凌晨02:30全量重建所有启用用户的12时辰基线
     * Cron表达式：秒 分 时 日 月 周
     */
    @Scheduled(cron = "0 30 2 * * ?")
    public void dailyBaselineRebuild() {
        LocalDate today = LocalDate.now();
        log.info("[基线重建调度] 开始全量基线重建，日期={}", today);

        // 查询所有启用状态的用户
        List<UserProfile> activeUsers = userProfileMapper.selectList(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getStatus, 1));

        if (activeUsers.isEmpty()) {
            log.info("[基线重建调度] 无启用用户，跳过");
            return;
        }

        int success = 0, failed = 0;
        for (UserProfile user : activeUsers) {
            try {
                baselineBuildService.buildAllSlotsForUser(user.getId(), today);
                success++;
            } catch (Exception e) {
                failed++;
                log.error("[基线重建调度] 用户 {} 基线重建失败", user.getId(), e);
            }
        }

        log.info("[基线重建调度] 完成，共{}用户，成功={}，失败={}", activeUsers.size(), success, failed);
    }
}
