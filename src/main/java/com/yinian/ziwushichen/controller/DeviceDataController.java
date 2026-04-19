package com.yinian.ziwushichen.controller;

import com.yinian.ziwushichen.common.enums.ActivitySceneEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.common.response.ApiResponse;
import com.yinian.ziwushichen.domain.entity.DeviceActivityRaw;
import com.yinian.ziwushichen.domain.request.DeviceActivityRequest;
import com.yinian.ziwushichen.domain.request.MeridianEvalRequest;
import com.yinian.ziwushichen.domain.response.MeridianEvalResponse;
import com.yinian.ziwushichen.engine.MeridianTimeEngine;
import com.yinian.ziwushichen.mapper.DeviceActivityRawMapper;
import com.yinian.ziwushichen.service.MeridianRealtimeEvaluateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 设备数据上报接口
 * 接收可穿戴设备推送的生命体征和活动量数据
 *
 * 路径前缀（context-path = /api）：
 *   POST /api/device/data/vitals   → 生命体征上报并触发实时评估
 *   POST /api/device/data/activity → 活动量独立上报（不触发评估）
 */
@Slf4j
@RestController
@RequestMapping("/device/data")
@RequiredArgsConstructor
public class DeviceDataController {

    private final MeridianRealtimeEvaluateService evaluateService;
    private final DeviceActivityRawMapper          activityRawMapper;
    private final MeridianTimeEngine               timeEngine;

    /**
     * 生命体征数据上报并触发完整实时评估
     *
     * 完整流程：保存原始数据 → 窗口聚合 → 场景识别 → 评分 → 颜色决策 → 文本生成 → 返回结果
     *
     * @param request 设备上报数据（含心率、血氧、RR间期、活动量、采集时间）
     * @return 完整实时评估结果（含7维度评分、健康色彩、三段摘要文本）
     */
    @PostMapping("/vitals")
    public ApiResponse<MeridianEvalResponse> uploadVitals(@Valid @RequestBody MeridianEvalRequest request) {
        log.info("生命体征上报 userId={} deviceId={} measureTime={}",
                request.getUserId(), request.getDeviceId(), request.getMeasureTime());
        MeridianEvalResponse response = evaluateService.evaluate(request);
        return ApiResponse.success(response, "评估完成");
    }

    /**
     * 活动量数据独立上报（步数、卡路里等）
     *
     * 仅保存原始活动记录，不触发实时评估。
     * 活动数据会在下次生命体征上报时被纳入窗口聚合。
     *
     * @param request 活动量数据（含步数、卡路里、活动场景）
     * @return 新建活动记录ID
     */
    @PostMapping("/activity")
    public ApiResponse<Long> uploadActivity(@Valid @RequestBody DeviceActivityRequest request) {
        log.info("活动数据上报 userId={} deviceId={} measureTime={}",
                request.getUserId(), request.getDeviceId(), request.getMeasureTime());

        // 解析时辰
        MeridianTimeSlotEnum slot = timeEngine.resolveTimeSlot(request.getMeasureTime());

        // 构建活动原始记录
        DeviceActivityRaw activity = new DeviceActivityRaw();
        activity.setUserId(request.getUserId());
        activity.setDeviceId(request.getDeviceId());
        activity.setStepCount(request.getStepCount());
        activity.setCalorieBurn(request.getCalorieBurn());
        activity.setMeasureTime(request.getMeasureTime());
        activity.setMeridianTimeSlot(slot);
        activity.setPeriodMinutes(request.getPeriodMinutes() != null ? request.getPeriodMinutes() : 5);
        if (request.getActivityScene() != null) {
            try {
                activity.setActivityScene(ActivitySceneEnum.valueOf(request.getActivityScene().toUpperCase()));
            } catch (IllegalArgumentException e) {
                log.debug("活动场景枚举无法解析，忽略: {}", request.getActivityScene());
            }
        }

        activityRawMapper.insert(activity);
        log.info("活动数据已保存 id={} slot={}", activity.getId(), slot);
        return ApiResponse.success(activity.getId(), "活动数据上报成功");
    }
}
