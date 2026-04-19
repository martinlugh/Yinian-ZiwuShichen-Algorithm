package com.yinian.ziwushichen.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.dto.*;
import com.yinian.ziwushichen.domain.entity.MeridianRealtimeResult;
import com.yinian.ziwushichen.domain.entity.MeridianTimeslotSummary;
import com.yinian.ziwushichen.engine.MeridianTimeEngine;
import com.yinian.ziwushichen.mapper.MeridianRealtimeResultMapper;
import com.yinian.ziwushichen.mapper.MeridianTimeslotSummaryMapper;
import com.yinian.ziwushichen.service.MeridianTimeslotSummaryService;
import com.yinian.ziwushichen.service.SummaryTextHelperService;
import com.yinian.ziwushichen.util.PhysioCalculatorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 时辰汇总服务实现
 * 在检测到时辰切换时，对刚结束的时辰内所有实时评估结果进行聚合，
 * 生成时辰级别的健康报告并落库，每用户每时辰每日仅生成一次。
 *
 * 时辰切换检测逻辑：
 *   currentSlotStart - 1min 所在时辰 = 上一时辰（prevSlot）
 *   summaryDate = prevSlot 开始时间所在日期（处理子时跨午夜）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeridianTimeslotSummaryServiceImpl implements MeridianTimeslotSummaryService {

    private final MeridianTimeEngine           timeEngine;
    private final MeridianRealtimeResultMapper realtimeResultMapper;
    private final MeridianTimeslotSummaryMapper timeslotSummaryMapper;
    private final SummaryTextHelperService     summaryTextHelperService;
    private final ObjectMapper                 objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkAndSummarize(Long userId, MeridianTimeSlotEnum currentSlot, LocalDateTime measureTime) {
        // 当前时辰的起始时间即为上一时辰的结束时间
        LocalDateTime currentSlotStart = timeEngine.getSlotStart(measureTime, currentSlot);

        // 取上一时辰内一个确定的时间点（当前时辰起始前1分钟）
        LocalDateTime prevSlotTime = currentSlotStart.minusMinutes(1);

        // 解析上一时辰及其边界
        MeridianTimeSlotEnum prevSlot      = timeEngine.resolveTimeSlot(prevSlotTime);
        LocalDateTime prevSlotStart        = timeEngine.getSlotStart(prevSlotTime, prevSlot);
        LocalDateTime prevSlotEnd          = currentSlotStart; // 两时辰共享边界

        // 汇总日期取上一时辰起始所在的日期（正确处理子时跨午夜）
        LocalDate summaryDate = prevSlotStart.toLocalDate();

        // 重复性检查：已存在汇总则跳过
        MeridianTimeslotSummary existing = timeslotSummaryMapper.selectByUserDateSlot(
                userId, summaryDate, prevSlot.name());
        if (existing != null) {
            return;
        }

        // 查询上一时辰所有实时评估结果
        List<MeridianRealtimeResult> results = realtimeResultMapper.selectByUserSlotWindow(
                userId, prevSlot.name(), prevSlotStart, prevSlotEnd);

        if (results == null || results.isEmpty()) {
            return; // 无数据，不生成汇总
        }

        doSummarize(userId, prevSlot, summaryDate, results);
    }

    // ========== 汇总执行 ==========

    private void doSummarize(Long userId, MeridianTimeSlotEnum slot, LocalDate summaryDate,
                              List<MeridianRealtimeResult> results) {
        // 过滤有效（非数据不足）评估结果
        List<MeridianRealtimeResult> validResults = results.stream()
                .filter(r -> r.getHealthColorStatus() != null
                        && r.getHealthColorStatus() != HealthColorStatusEnum.DATA_INSUFFICIENT)
                .collect(Collectors.toList());

        int evalCount     = results.size();
        int summaryStatus; // 1=已完成, 2=数据不足

        MeridianTimeslotSummary summary = new MeridianTimeslotSummary();
        summary.setUserId(userId);
        summary.setSummaryDate(summaryDate);
        summary.setMeridianTimeSlot(slot);
        summary.setEvalCount(evalCount);

        if (validResults.isEmpty()) {
            // 所有结果均为 DATA_INSUFFICIENT，数据不足
            summary.setFinalHealthColorStatus(HealthColorStatusEnum.DATA_INSUFFICIENT);
            summary.setFinalOverallScore(0.0);
            summary.setSummaryStatus(2);
            timeslotSummaryMapper.insert(summary);
            log.info("时辰汇总完成（数据不足）：userId={}, slot={}, date={}", userId, slot, summaryDate);
            return;
        }

        // 各维度均值
        double avgOverall   = avg(validResults, r -> r.getOverallScore());
        double avgLoad      = avg(validResults, r -> r.getLoadScore());
        double avgRecovery  = avg(validResults, r -> r.getRecoveryHealthScore());
        double avgOxygen    = avg(validResults, r -> r.getOxygenScore());
        double avgRhythm    = avg(validResults, r -> r.getRhythmMatchScore());
        double avgBaseline  = avg(validResults, r -> r.getBaselineDeviationScore());
        double avgConf      = avg(validResults, r -> r.getConfidenceScore());

        // 最终颜色由综合评分均值决定（历史汇总不需要迟滞防抖）
        HealthColorStatusEnum finalColor = scoreToColor(avgOverall);

        // 构建聚合评分结果（用于文本生成）
        ScoringResult aggregateScoring = buildAggregateScoringResult(
                validResults, avgOverall, avgLoad, avgRecovery, avgOxygen, avgRhythm, avgBaseline, avgConf);

        // 构建窗口数据占位（无精确原始数据，文本生成使用默认描述）
        WindowAggregateData placeholderWindow = WindowAggregateData.builder()
                .validDataPointCount(validResults.size())
                .dataCompleteness(1.0)
                .build();

        // 生成时辰汇总文本
        TextSummaryInput textInput = TextSummaryInput.builder()
                .meridianTimeSlot(slot)
                .healthColorStatus(finalColor)
                .scoringResult(aggregateScoring)
                .colorDecisionResult(ColorDecisionResult.builder()
                        .healthColorStatus(finalColor)
                        .build())
                .windowData(placeholderWindow)
                .timeslotSummaryMode(true)
                .build();
        TextSummaryOutput textOutput = summaryTextHelperService.generateSummary(textInput);

        // 填充实体并落库
        summary.setAvgOverallScore(avgOverall);
        summary.setAvgLoadScore(avgLoad);
        summary.setAvgRecoveryHealthScore(avgRecovery);
        summary.setAvgOxygenScore(avgOxygen);
        summary.setAvgRhythmMatchScore(avgRhythm);
        summary.setAvgBaselineDeviationScore(avgBaseline);
        summary.setAvgConfidenceScore(avgConf);
        summary.setFinalHealthColorStatus(finalColor);
        summary.setFinalOverallScore(avgOverall);
        // 合并西医摘要与中医摘要为时辰健康摘要
        summary.setTimeslotHealthSummary(
                textOutput.getMedicalSummary() + " " + textOutput.getTcmMeridianSummary());
        summary.setTimeslotActionAdvice(textOutput.getActionAdvice());
        summary.setSummaryStatus(1);

        timeslotSummaryMapper.insert(summary);
        log.info("时辰汇总完成：userId={}, slot={}, date={}, evalCount={}, finalColor={}",
                userId, slot, summaryDate, evalCount, finalColor);
    }

    // ========== 辅助方法 ==========

    private double avg(List<MeridianRealtimeResult> results,
                       java.util.function.Function<MeridianRealtimeResult, Double> extractor) {
        return results.stream()
                .map(extractor)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private HealthColorStatusEnum scoreToColor(double avgOverall) {
        if (avgOverall >= 80) return HealthColorStatusEnum.HEALTHY;
        if (avgOverall >= 60) return HealthColorStatusEnum.SUB_HEALTH;
        return HealthColorStatusEnum.IMBALANCE_ALERT;
    }

    private ScoringResult buildAggregateScoringResult(List<MeridianRealtimeResult> validResults,
                                                       double overall, double load, double recovery,
                                                       double oxygen, double rhythm,
                                                       double baseline, double confidence) {
        // 从最新一条评估记录中提取主驱动因素
        List<String> mainDrivers = Collections.emptyList();
        MeridianRealtimeResult latest = validResults.get(validResults.size() - 1);
        if (latest.getMainDrivers() != null) {
            try {
                mainDrivers = objectMapper.readValue(
                        latest.getMainDrivers(), new TypeReference<List<String>>() {});
            } catch (Exception e) {
                log.debug("主驱动因素反序列化失败: {}", e.getMessage());
            }
        }

        return ScoringResult.builder()
                .overallScore(overall)
                .loadScore(load)
                .recoveryHealthScore(recovery)
                .oxygenScore(oxygen)
                .rhythmMatchScore(rhythm)
                .baselineDeviationScore(baseline)
                .confidenceScore(confidence)
                .mainDrivers(mainDrivers)
                .criticalAbnormalities(Collections.emptyList())
                .build();
    }
}
