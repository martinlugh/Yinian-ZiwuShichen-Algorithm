package com.yinian.ziwushichen.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yinian.ziwushichen.common.enums.*;
import com.yinian.ziwushichen.domain.dto.*;
import com.yinian.ziwushichen.domain.entity.*;
import com.yinian.ziwushichen.domain.request.MeridianEvalRequest;
import com.yinian.ziwushichen.domain.response.MeridianEvalResponse;
import com.yinian.ziwushichen.domain.vo.SlotRuleConfigVO;
import com.yinian.ziwushichen.engine.MeridianTimeEngine;
import com.yinian.ziwushichen.mapper.*;
import com.yinian.ziwushichen.service.*;
import com.yinian.ziwushichen.util.PhysioCalculatorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 时辰实时健康评估服务实现
 * 编排完整评估流程：原始数据落库 → 窗口聚合 → 场景识别 → 基线选取 →
 * 评分 → 颜色决策 → 文本生成 → 结果落库 → 时辰汇总触发
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeridianRealtimeEvaluateServiceImpl implements MeridianRealtimeEvaluateService {

    private final MeridianTimeEngine             timeEngine;
    private final DeviceVitalRawMapper           vitalRawMapper;
    private final DeviceActivityRawMapper        activityRawMapper;
    private final UserMeridianBaselineMapper     baselineMapper;
    private final MeridianRealtimeResultMapper   realtimeResultMapper;
    private final MeridianModelProgressMapper    modelProgressMapper;
    private final ActivitySceneService           activitySceneService;
    private final MeridianHealthScoringService   scoringService;
    private final HealthColorDecisionService     colorDecisionService;
    private final SummaryTextHelperService       summaryTextHelperService;
    private final MeridianRuleConfigLoadService  ruleConfigLoadService;
    private final MeridianTimeslotSummaryService timeslotSummaryService;
    private final ObjectMapper                   objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MeridianEvalResponse evaluate(MeridianEvalRequest request) {
        LocalDateTime measureTime = request.getMeasureTime();
        Long userId = request.getUserId();

        // 1. 解析当前时辰
        MeridianTimeSlotEnum slot = timeEngine.resolveTimeSlot(measureTime);

        // 2. 持久化生命体征原始数据
        DeviceVitalRaw vital = buildVitalRaw(request, slot);
        vitalRawMapper.insert(vital);

        // 3. 持久化活动数据（可选）
        Long activityRawId = null;
        if (hasActivityData(request)) {
            DeviceActivityRaw activity = buildActivityRaw(request, slot);
            activityRawMapper.insert(activity);
            activityRawId = activity.getId();
        }

        // 4. 构建时间窗口上下文
        TimeWindowContext windowCtx = timeEngine.buildWindowContext(measureTime, slot);

        // 5. 查询窗口内生命体征数据（含刚插入的本条）
        List<DeviceVitalRaw> windowVitals = vitalRawMapper.selectByUserSlotWindow(
                userId, slot.name(), windowCtx.getWindowStart(), windowCtx.getWindowEnd());

        // 6. 查询窗口内活动数据
        List<DeviceActivityRaw> windowActivities = activityRawMapper.selectByUserSlotWindow(
                userId, slot.name(), windowCtx.getWindowStart(), windowCtx.getWindowEnd());

        // 7. 聚合窗口统计数据
        WindowAggregateData windowData = aggregateWindowData(windowVitals, windowActivities, windowCtx);

        // 8. 活动场景识别
        ActivitySceneClassifyInput sceneInput = buildSceneInput(request, slot);
        ActivitySceneResult sceneResult = activitySceneService.classify(sceneInput);

        // 9. 选择最优基线
        UserMeridianBaseline baseline = baselineMapper.selectBestCurrentBaseline(userId, slot.name());

        // 10. 加载规则配置
        SlotRuleConfigVO ruleConfig = ruleConfigLoadService.getSlotConfig(slot);

        // 11. 健康评分
        ScoringInput scoringInput = ScoringInput.builder()
                .windowData(windowData)
                .baseline(baseline)
                .activitySceneResult(sceneResult)
                .timeWindowContext(windowCtx)
                .slotRuleConfig(ruleConfig)
                .build();
        ScoringResult scoringResult = scoringService.score(scoringInput);

        // 12. 获取本时辰内历史颜色（供迟滞防抖使用）
        List<HealthColorStatusEnum> recentColors = fetchRecentColors(userId, slot, windowCtx);
        HealthColorStatusEnum prevColor = recentColors.isEmpty()
                ? null : recentColors.get(recentColors.size() - 1);

        // 13. 颜色决策
        ColorDecisionInput colorInput = ColorDecisionInput.builder()
                .scoringResult(scoringResult)
                .meridianTimeSlot(slot)
                .minimumWindowReached(windowCtx.isMinimumWindowReached())
                .siSlotIsolationCleared(windowCtx.isSiSlotIsolationCleared())
                .previousColorStatus(prevColor)
                .recentColors(recentColors)
                .build();
        ColorDecisionResult colorResult = colorDecisionService.decide(colorInput);

        // 14. 生成文本摘要
        TextSummaryInput textInput = TextSummaryInput.builder()
                .meridianTimeSlot(slot)
                .healthColorStatus(colorResult.getHealthColorStatus())
                .scoringResult(scoringResult)
                .colorDecisionResult(colorResult)
                .windowData(windowData)
                .activitySceneResult(sceneResult)
                .baseline(baseline)
                .timeslotSummaryMode(false)
                .build();
        TextSummaryOutput textOutput = summaryTextHelperService.generateSummary(textInput);

        // 15. 持久化实时评估结果
        MeridianRealtimeResult result = buildRealtimeResult(
                userId, vital.getId(), activityRawId, slot, measureTime,
                scoringResult, colorResult, textOutput, baseline);
        realtimeResultMapper.insert(result);

        // 16. 触发时辰汇总检测（进入新时辰时汇总上一时辰，非核心流程）
        try {
            timeslotSummaryService.checkAndSummarize(userId, slot, measureTime);
        } catch (Exception e) {
            log.warn("时辰汇总触发异常，不影响本次评估。userId={}, slot={}", userId, slot, e);
        }

        // 17. 查询模型成熟度（透明度展示）
        MeridianModelProgress progress = modelProgressMapper.selectByUserAndSlot(userId, slot.name());
        Double maturityPercent = progress != null ? progress.getModelMaturityPercent() : 0.0;

        // 18. 构建并返回响应
        return buildResponse(result, slot, scoringResult, colorResult, textOutput, baseline, maturityPercent);
    }

    // ========== 原始数据构建 ==========

    private DeviceVitalRaw buildVitalRaw(MeridianEvalRequest request, MeridianTimeSlotEnum slot) {
        DeviceVitalRaw vital = new DeviceVitalRaw();
        vital.setUserId(request.getUserId());
        vital.setDeviceId(request.getDeviceId());
        vital.setHeartRate(request.getHeartRate());
        vital.setSpo2(request.getSpo2());
        vital.setRrIntervals(serializeToJson(request.getRrIntervals()));
        vital.setDeviceStressScore(request.getDeviceStressScore());
        vital.setDeviceFatigueScore(request.getDeviceFatigueScore());
        vital.setDeviceRecoveryScore(request.getDeviceRecoveryScore());
        vital.setMeasureTime(request.getMeasureTime());
        vital.setMeridianTimeSlot(slot);
        vital.setDataQualityFlag(1);
        if (request.getEmotionState() != null) {
            try {
                vital.setEmotionState(EmotionStateEnum.valueOf(request.getEmotionState()));
            } catch (IllegalArgumentException e) {
                log.debug("情绪状态枚举值无法解析：{}", request.getEmotionState());
            }
        }
        return vital;
    }

    private boolean hasActivityData(MeridianEvalRequest request) {
        return request.getStepCount() != null || request.getCalorieBurn() != null;
    }

    private DeviceActivityRaw buildActivityRaw(MeridianEvalRequest request, MeridianTimeSlotEnum slot) {
        DeviceActivityRaw activity = new DeviceActivityRaw();
        activity.setUserId(request.getUserId());
        activity.setDeviceId(request.getDeviceId());
        activity.setStepCount(request.getStepCount());
        activity.setCalorieBurn(request.getCalorieBurn());
        activity.setMeasureTime(request.getMeasureTime());
        activity.setMeridianTimeSlot(slot);
        activity.setPeriodMinutes(5);
        if (request.getActivityScene() != null) {
            try {
                activity.setActivityScene(ActivitySceneEnum.valueOf(request.getActivityScene()));
            } catch (IllegalArgumentException e) {
                log.debug("活动场景枚举值无法解析：{}", request.getActivityScene());
            }
        }
        return activity;
    }

    // ========== 窗口聚合 ==========

    private WindowAggregateData aggregateWindowData(List<DeviceVitalRaw> vitals,
                                                     List<DeviceActivityRaw> activities,
                                                     TimeWindowContext ctx) {
        int count = vitals != null ? vitals.size() : 0;
        double expectedCount = Math.max(1.0, ctx.getAccumulatedWindowMinutes() / 5.0);
        double completeness  = Math.min(1.0, count / expectedCount);

        if (count == 0) {
            return WindowAggregateData.builder()
                    .validDataPointCount(0)
                    .dataCompleteness(completeness)
                    .totalStepCount(0)
                    .totalCalorieBurn(0.0)
                    .build();
        }

        // 心率
        List<Double> hrs = vitals.stream()
                .filter(v -> v.getHeartRate() != null)
                .map(v -> v.getHeartRate().doubleValue())
                .collect(Collectors.toList());
        double avgHr = PhysioCalculatorUtil.calcMean(hrs);
        double maxHr = hrs.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double minHr = hrs.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);

        // 血氧
        List<Double> spo2s = vitals.stream()
                .map(DeviceVitalRaw::getSpo2).filter(Objects::nonNull)
                .collect(Collectors.toList());
        double avgSpo2 = PhysioCalculatorUtil.calcMean(spo2s);
        double minSpo2 = spo2s.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);

        // HRV：合并所有RR间期后统一计算
        List<List<Double>> allRrLists = vitals.stream()
                .map(v -> PhysioCalculatorUtil.parseRrIntervals(v.getRrIntervals()))
                .filter(l -> !l.isEmpty())
                .collect(Collectors.toList());
        List<Double> combinedRr = allRrLists.stream()
                .flatMap(Collection::stream)
                .collect(Collectors.toList());
        double avgRmssd = PhysioCalculatorUtil.calcCombinedRmssd(allRrLists);
        double avgSdnn  = combinedRr.size() >= 2 ? PhysioCalculatorUtil.calcSdnn(combinedRr) : -1.0;

        // 设备评分
        List<Double> stresses  = collectNonNull(vitals, DeviceVitalRaw::getDeviceStressScore);
        List<Double> fatigues  = collectNonNull(vitals, DeviceVitalRaw::getDeviceFatigueScore);
        List<Double> recoveries = collectNonNull(vitals, DeviceVitalRaw::getDeviceRecoveryScore);

        // 活动汇总
        int totalSteps = activities == null ? 0 :
                activities.stream().mapToInt(a -> a.getStepCount() != null ? a.getStepCount() : 0).sum();
        double totalCalories = activities == null ? 0.0 :
                activities.stream().mapToDouble(a -> a.getCalorieBurn() != null ? a.getCalorieBurn() : 0.0).sum();

        return WindowAggregateData.builder()
                .validDataPointCount(count)
                .dataCompleteness(completeness)
                .avgHeartRate(avgHr > 0 ? avgHr : null)
                .maxHeartRate(maxHr > 0 ? maxHr : null)
                .minHeartRate(minHr > 0 ? minHr : null)
                .avgSpo2(avgSpo2 > 0 ? avgSpo2 : null)
                .minSpo2(minSpo2 > 0 ? minSpo2 : null)
                .avgRmssd(avgRmssd > 0 ? avgRmssd : null)
                .avgSdnn(avgSdnn > 0 ? avgSdnn : null)
                .avgDeviceStressScore(!stresses.isEmpty() ? PhysioCalculatorUtil.calcMean(stresses) : null)
                .avgDeviceFatigueScore(!fatigues.isEmpty() ? PhysioCalculatorUtil.calcMean(fatigues) : null)
                .avgDeviceRecoveryScore(!recoveries.isEmpty() ? PhysioCalculatorUtil.calcMean(recoveries) : null)
                .totalStepCount(totalSteps)
                .totalCalorieBurn(totalCalories)
                .build();
    }

    private <T, R> List<R> collectNonNull(List<T> source,
                                           java.util.function.Function<T, R> extractor) {
        return source.stream().map(extractor).filter(Objects::nonNull).collect(Collectors.toList());
    }

    // ========== 场景输入构建 ==========

    private ActivitySceneClassifyInput buildSceneInput(MeridianEvalRequest request,
                                                        MeridianTimeSlotEnum slot) {
        return ActivitySceneClassifyInput.builder()
                .userId(request.getUserId())
                .heartRate(request.getHeartRate())
                .stepCount(request.getStepCount())
                .calorieBurn(request.getCalorieBurn())
                .deviceStressScore(request.getDeviceStressScore())
                .deviceRecoveryScore(request.getDeviceRecoveryScore())
                .deviceFatigueScore(request.getDeviceFatigueScore())
                .periodMinutes(5)
                .meridianTimeSlot(slot)
                .build();
    }

    // ========== 历史颜色查询（用于迟滞防抖）==========

    private List<HealthColorStatusEnum> fetchRecentColors(Long userId,
                                                           MeridianTimeSlotEnum slot,
                                                           TimeWindowContext ctx) {
        // 查询本时辰内所有已存储的评估结果（用于提取历史颜色序列）
        List<MeridianRealtimeResult> slotResults = realtimeResultMapper.selectByUserSlotWindow(
                userId, slot.name(), ctx.getSlotStart(), ctx.getWindowEnd());
        if (slotResults == null || slotResults.isEmpty()) return Collections.emptyList();
        // 取最多5条最近记录
        int fromIdx = Math.max(0, slotResults.size() - 5);
        return slotResults.subList(fromIdx, slotResults.size()).stream()
                .map(MeridianRealtimeResult::getHealthColorStatus)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // ========== 实时结果构建 ==========

    private MeridianRealtimeResult buildRealtimeResult(Long userId, Long vitalRawId, Long activityRawId,
                                                        MeridianTimeSlotEnum slot, LocalDateTime measureTime,
                                                        ScoringResult scoring, ColorDecisionResult color,
                                                        TextSummaryOutput text, UserMeridianBaseline baseline) {
        ConfidenceLevelEnum confidenceLevel = ConfidenceLevelEnum.fromScore(scoring.getConfidenceScore());
        MeridianRealtimeResult result = new MeridianRealtimeResult();
        result.setUserId(userId);
        result.setVitalRawId(vitalRawId);
        result.setActivityRawId(activityRawId);
        result.setMeridianTimeSlot(slot);
        result.setMeasureTime(measureTime);
        result.setOverallScore(scoring.getOverallScore());
        result.setLoadScore(scoring.getLoadScore());
        result.setRecoveryHealthScore(scoring.getRecoveryHealthScore());
        result.setOxygenScore(scoring.getOxygenScore());
        result.setRhythmMatchScore(scoring.getRhythmMatchScore());
        result.setBaselineDeviationScore(scoring.getBaselineDeviationScore());
        result.setConfidenceScore(scoring.getConfidenceScore());
        result.setConfidenceLevel(confidenceLevel);
        result.setHealthColorStatus(color.getHealthColorStatus());
        result.setMainDrivers(serializeToJson(scoring.getMainDrivers()));
        result.setColorChangeReason(color.getColorChangeReason());
        result.setMedicalSummary(text.getMedicalSummary());
        result.setTcmMeridianSummary(text.getTcmMeridianSummary());
        result.setActionAdvice(text.getActionAdvice());
        if (baseline != null) {
            result.setUsedBaselineId(baseline.getId());
            result.setUsedBaselineType(baseline.getBaselineType() != null
                    ? baseline.getBaselineType().name() : null);
        }
        return result;
    }

    // ========== 响应构建 ==========

    private MeridianEvalResponse buildResponse(MeridianRealtimeResult result,
                                                MeridianTimeSlotEnum slot,
                                                ScoringResult scoring,
                                                ColorDecisionResult color,
                                                TextSummaryOutput text,
                                                UserMeridianBaseline baseline,
                                                Double maturityPercent) {
        HealthColorStatusEnum finalColor = color.getHealthColorStatus();
        ConfidenceLevelEnum confidenceLevel = ConfidenceLevelEnum.fromScore(scoring.getConfidenceScore());

        MeridianEvalResponse response = new MeridianEvalResponse();
        response.setResultId(result.getId());
        response.setUserId(result.getUserId());
        response.setMeridianTimeSlot(slot);
        response.setMeridianTimeSlotName(slot.getDisplayName());
        response.setMeridianName(slot.getMeridian());
        response.setMeasureTime(result.getMeasureTime());
        response.setOverallScore(scoring.getOverallScore());
        response.setLoadScore(scoring.getLoadScore());
        response.setRecoveryHealthScore(scoring.getRecoveryHealthScore());
        response.setOxygenScore(scoring.getOxygenScore());
        response.setRhythmMatchScore(scoring.getRhythmMatchScore());
        response.setBaselineDeviationScore(scoring.getBaselineDeviationScore());
        response.setConfidenceScore(scoring.getConfidenceScore());
        response.setConfidenceLevel(confidenceLevel);
        response.setConfidenceLevelName(confidenceLevel.getDisplayName());
        response.setHealthColorStatus(finalColor);
        response.setHealthColorCode(finalColor.getColorCode());
        response.setHealthColorName(finalColor.getDisplayName());
        response.setMainDrivers(scoring.getMainDrivers());
        response.setColorChangeReason(color.getColorChangeReason());
        response.setMedicalSummary(text.getMedicalSummary());
        response.setTcmMeridianSummary(text.getTcmMeridianSummary());
        response.setActionAdvice(text.getActionAdvice());
        if (baseline != null && baseline.getBaselineType() != null) {
            response.setUsedBaselineTypeName(baseline.getBaselineType().getDisplayName());
        }
        response.setModelMaturityPercent(maturityPercent != null ? maturityPercent : 0.0);
        return response;
    }

    // ========== 工具方法 ==========

    private String serializeToJson(Object obj) {
        if (obj == null) return "[]";
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.warn("JSON序列化失败: {}", e.getMessage());
            return "[]";
        }
    }
}
