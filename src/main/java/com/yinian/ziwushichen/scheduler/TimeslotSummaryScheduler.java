package com.yinian.ziwushichen.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.entity.UserProfile;
import com.yinian.ziwushichen.engine.MeridianTimeEngine;
import com.yinian.ziwushichen.mapper.UserProfileMapper;
import com.yinian.ziwushichen.service.MeridianTimeslotSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 时辰结束汇总定时任务
 *
 * 在每个时辰结束后1分钟触发，对刚结束的时辰进行全量汇总。
 * 12个时辰结束时间：01:00/03:00/05:00/07:00/09:00/11:00/13:00/15:00/17:00/19:00/21:00/23:00
 * 调度在各时间点过后第1分钟（01:01等）执行，此时已进入下一时辰，符合 checkAndSummarize 的检测逻辑。
 *
 * 服务层幂等保护：若汇总已存在则跳过，安全重复执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimeslotSummaryScheduler {

    private final MeridianTimeslotSummaryService timeslotSummaryService;
    private final MeridianTimeEngine             timeEngine;
    private final UserProfileMapper              userProfileMapper;

    /**
     * 在每个时辰结束后第1分钟触发（01:01, 03:01, 05:01, ...23:01）
     * 对刚结束的时辰进行实时评估汇总，生成时辰健康报告
     */
    @Scheduled(cron = "0 1 1,3,5,7,9,11,13,15,17,19,21,23 * * ?")
    public void summarizeEndedTimeslot() {
        LocalDateTime now = LocalDateTime.now();
        MeridianTimeSlotEnum currentSlot = timeEngine.resolveTimeSlot(now);
        log.info("[时辰汇总调度] 触发，当前时辰={}，开始为所有用户生成上一时辰汇总", currentSlot.getDisplayName());

        List<UserProfile> activeUsers = userProfileMapper.selectList(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getStatus, 1));

        if (activeUsers.isEmpty()) {
            log.info("[时辰汇总调度] 无启用用户，跳过");
            return;
        }

        int success = 0, skipped = 0, failed = 0;
        for (UserProfile user : activeUsers) {
            try {
                timeslotSummaryService.checkAndSummarize(user.getId(), currentSlot, now);
                success++;
            } catch (Exception e) {
                failed++;
                log.error("[时辰汇总调度] 用户 {} 时辰汇总失败", user.getId(), e);
            }
        }

        log.info("[时辰汇总调度] 完成，共{}用户，处理={}，失败={}", activeUsers.size(), success, failed);
    }
}
