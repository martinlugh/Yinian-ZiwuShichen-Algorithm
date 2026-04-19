package com.yinian.ziwushichen.scheduler;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.engine.MeridianTimeEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 实时评估监控调度任务
 *
 * 每5分钟运行一次，输出当前时辰信息和系统健康状态（心跳日志）。
 * 实时评估的核心驱动由设备数据上报接口（POST /device/data/vitals）触发，
 * 本调度任务作为安全网，可在此扩展以下场景：
 *   - 检查是否有用户长时间未上报数据（设备离线告警）
 *   - 触发对最近上报但尚未评估的数据进行补偿评估
 *   - 周期性导出评估摘要至监控系统
 *
 * 当前实现为基础心跳模式，生产环境可按需扩展上述功能。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MeridianEvalScheduler {

    private final MeridianTimeEngine timeEngine;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * 每5分钟输出当前时辰状态（系统心跳）
     * fixedRate=300000ms = 5分钟
     */
    @Scheduled(fixedRate = 300_000)
    public void heartbeat() {
        LocalDateTime now = LocalDateTime.now();
        MeridianTimeSlotEnum currentSlot = timeEngine.resolveTimeSlot(now);
        LocalDateTime slotStart = timeEngine.getSlotStart(now, currentSlot);
        LocalDateTime slotEnd   = timeEngine.getSlotEnd(now, currentSlot);
        boolean nearEnd = timeEngine.isNearSlotEnd(now);

        log.info("[实时评估调度] 系统心跳 时间={} 当前时辰={} ({}~{}) 接近结束={}",
                now.format(FMT),
                currentSlot.getDisplayName(),
                slotStart.format(FMT),
                slotEnd.format(FMT),
                nearEnd ? "是" : "否");
    }
}
