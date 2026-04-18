package com.yinian.ziwushichen.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.yinian.ziwushichen.common.constants.MeridianConstants;
import com.yinian.ziwushichen.common.enums.*;
import com.yinian.ziwushichen.domain.dto.BaselineBuildContext;
import com.yinian.ziwushichen.domain.dto.BaselineFilterInput;
import com.yinian.ziwushichen.domain.dto.BaselineFilterResult;
import com.yinian.ziwushichen.domain.entity.*;
import com.yinian.ziwushichen.mapper.*;
import com.yinian.ziwushichen.service.BaselineHealthFilterService;
import com.yinian.ziwushichen.service.MeridianBaselineBuildService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 子午时辰个人基线构建服务实现
 *
 * 核心流程：
 *   1. 从 baseline_candidate_segment 收集近期同时辰候选片段
 *   2. 关联 meridian_window_snapshot 获取聚合统计数据
 *   3. 经 BaselineHealthFilterService 过滤，获取各片段合格等级和权重
 *   4. 按优先级决策目标基线类型（PERSONAL_HEALTHY / PERSONAL_STABLE / GENERAL_REFERENCE）
 *   5. 加权计算各生理指标的均值和标准差
 *   6. 持久化 user_meridian_baseline，更新 meridian_model_progress
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeridianBaselineBuildServiceImpl implements MeridianBaselineBuildService {

    private final BaselineCandidateSegmentMapper candidateSegmentMapper;
    private final MeridianWindowSnapshotMapper   snapshotMapper;
    private final UserMeridianBaselineMapper      baselineMapper;
    private final MeridianModelProgressMapper     progressMapper;
    private final BaselineHealthFilterService     filterService;

    /** PERSONAL_HEALTHY 构建所需最少 HIGH_QUALITY 候选天数 */
    private static final int MIN_HIGH_QUALITY_DAYS = 5;
    /** PERSONAL_HEALTHY 候选数据回溯天数 */
    private static final int HEALTHY_LOOKBACK_DAYS = 30;

    /** PERSONAL_STABLE 构建所需最少 ELIGIBLE 候选天数（HIGH_QUALITY 也算入）*/
    private static final int MIN_ELIGIBLE_DAYS = 3;
    /** PERSONAL_STABLE 候选数据回溯天数 */
    private static final int STABLE_LOOKBACK_DAYS = 14;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserMeridianBaseline buildOrRefreshBaseline(Long userId, MeridianTimeSlotEnum slot, LocalDate buildDate) {
        log.info("开始构建基线 userId={} slot={} buildDate={}", userId, slot, buildDate);

        // === 尝试构建 PERSONAL_HEALTHY ===
        List<BaselineCandidateSegment> highQualityCandidates = candidateSegmentMapper
                .selectHighQualityCandidates(userId, slot.name(),
                        buildDate.minusDays(HEALTHY_LOOKBACK_DAYS), buildDate.minusDays(1));

        if (highQualityCandidates.size() >= MIN_HIGH_QUALITY_DAYS) {
            BaselineBuildContext ctx = assembleBuildContext(
                    userId, slot, buildDate, BaselineTypeEnum.PERSONAL_HEALTHY, highQualityCandidates);
            UserMeridianBaseline baseline = computeAndPersistBaseline(ctx);
            updateModelProgress(userId, slot, BaselineTypeEnum.PERSONAL_HEALTHY,
                    baseline.getId(), buildDate, highQualityCandidates.size());
            log.info("PERSONAL_HEALTHY 基线构建成功 userId={} slot={} id={}", userId, slot, baseline.getId());
            return baseline;
        }

        // === 尝试构建 PERSONAL_STABLE ===
        List<BaselineCandidateSegment> eligibleCandidates = candidateSegmentMapper
                .selectEligibleCandidates(userId, slot.name(),
                        buildDate.minusDays(STABLE_LOOKBACK_DAYS), buildDate.minusDays(1));

        if (eligibleCandidates.size() >= MIN_ELIGIBLE_DAYS) {
            BaselineBuildContext ctx = assembleBuildContext(
                    userId, slot, buildDate, BaselineTypeEnum.PERSONAL_STABLE, eligibleCandidates);
            UserMeridianBaseline baseline = computeAndPersistBaseline(ctx);
            updateModelProgress(userId, slot, BaselineTypeEnum.PERSONAL_STABLE,
                    baseline.getId(), buildDate, eligibleCandidates.size());
            log.info("PERSONAL_STABLE 基线构建成功 userId={} slot={} id={}", userId, slot, baseline.getId());
            return baseline;
        }

        // === 降级使用 GENERAL_REFERENCE ===
        log.info("候选数据不足，使用通用参考基线 userId={} slot={}", userId, slot);
        UserMeridianBaseline generalBaseline = buildGeneralReferenceBaseline(userId, slot, buildDate);
        updateModelProgress(userId, slot, BaselineTypeEnum.GENERAL_REFERENCE,
                generalBaseline.getId(), buildDate, 0);
        return generalBaseline;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void buildAllSlotsForUser(Long userId, LocalDate buildDate) {
        for (MeridianTimeSlotEnum slot : MeridianTimeSlotEnum.values()) {
            try {
                buildOrRefreshBaseline(userId, slot, buildDate);
            } catch (Exception e) {
                log.error("全量基线构建失败 userId={} slot={}", userId, slot, e);
            }
        }
    }

    /**
     * 组装基线构建上下文：关联快照、执行过滤，按权重排序候选
     */
    private BaselineBuildContext assembleBuildContext(Long userId, MeridianTimeSlotEnum slot,
                                                      LocalDate buildDate, BaselineTypeEnum targetType,
                                                      List<BaselineCandidateSegment> rawCandidates) {
        List<BaselineCandidateSegment> eligible   = new ArrayList<>();
        List<MeridianWindowSnapshot>   snapshots  = new ArrayList<>();
        List<BaselineFilterResult>     filterResults = new ArrayList<>();

        LocalDate dataStart = buildDate;
        LocalDate dataEnd   = buildDate.minusDays(1);

        for (BaselineCandidateSegment candidate : rawCandidates) {
            MeridianWindowSnapshot snapshot = snapshotMapper.selectById(candidate.getSnapshotId());
            if (snapshot == null) {
                log.warn("快照不存在 snapshotId={}", candidate.getSnapshotId());
                continue;
            }

            // 将快照数据转换为过滤输入，运行健康过滤
            BaselineFilterInput filterInput = snapshotToFilterInput(snapshot, candidate);
            BaselineFilterResult filterResult = filterService.filter(filterInput);

            // 过滤后仍需判断是否达到目标类型的质量要求
            if (filterResult.getBaselineTypeUsed() == null) {
                continue;
            }
            if (targetType == BaselineTypeEnum.PERSONAL_HEALTHY
                    && filterResult.getBaselineEligibilityLevel() != BaselineEligibilityLevelEnum.HIGH_QUALITY) {
                continue;
            }

            eligible.add(candidate);
            snapshots.add(snapshot);
            filterResults.add(filterResult);

            // 追踪日期范围
            if (candidate.getSegmentDate().isBefore(dataStart)) {
                dataStart = candidate.getSegmentDate();
            }
            if (candidate.getSegmentDate().isAfter(dataEnd)) {
                dataEnd = candidate.getSegmentDate();
            }
        }

        return BaselineBuildContext.builder()
                .userId(userId)
                .meridianTimeSlot(slot)
                .buildDate(buildDate)
                .targetBaselineType(targetType)
                .eligibleSegments(eligible)
                .segmentSnapshots(snapshots)
                .filterResults(filterResults)
                .candidateDayCount(eligible.size())
                .dataStartDate(dataStart)
                .dataEndDate(dataEnd)
                .build();
    }

    /**
     * 将快照聚合数据映射为基线过滤输入
     */
    private BaselineFilterInput snapshotToFilterInput(MeridianWindowSnapshot snapshot,
                                                       BaselineCandidateSegment candidate) {
        ActivitySceneEnum scene = null;
        if (snapshot.getDominantEmotionState() != null) {
            // dominant_emotion_state 存储的是情绪，活动场景另行推断
            // 此处以候选片段得分作为质量参考，场景设为 UNKNOWN 防止过度惩罚
        }
        return BaselineFilterInput.builder()
                .userId(snapshot.getUserId())
                .segmentDate(snapshot.getSnapshotDate())
                .meridianTimeSlot(snapshot.getMeridianTimeSlot())
                .snapshotId(snapshot.getId())
                .avgHeartRate(snapshot.getAvgHeartRate())
                .maxHeartRate(snapshot.getMaxHeartRate())
                .minHeartRate(snapshot.getMinHeartRate())
                .validHeartRateCount(snapshot.getValidHeartRateCount())
                .avgSpo2(snapshot.getAvgSpo2())
                .minSpo2(snapshot.getMinSpo2())
                .hrvRmssd(snapshot.getHrvRmssd())
                .hrvSdnn(snapshot.getHrvSdnn())
                .avgDeviceStressScore(snapshot.getAvgDeviceStressScore())
                .avgDeviceFatigueScore(snapshot.getAvgDeviceFatigueScore())
                .avgDeviceRecoveryScore(snapshot.getAvgDeviceRecoveryScore())
                .totalStepCount(snapshot.getTotalStepCount())
                .totalCalorieBurn(snapshot.getTotalCalorieBurn())
                .dominantActivityScene(scene)
                .dataCompleteness(snapshot.getDataCompleteness())
                .build();
    }

    /**
     * 加权计算各生理指标的基线统计值，持久化到 user_meridian_baseline
     */
    @Transactional(rollbackFor = Exception.class)
    protected UserMeridianBaseline computeAndPersistBaseline(BaselineBuildContext ctx) {
        List<MeridianWindowSnapshot> snapshots = ctx.getSegmentSnapshots();
        List<BaselineFilterResult>   results   = ctx.getFilterResults();
        int n = snapshots.size();

        // 计算各候选片段的归一化权重（基于 baselineHealthScore）
        double[] weights = new double[n];
        double   sumW    = 0;
        for (int i = 0; i < n; i++) {
            weights[i] = results.get(i).getBaselineEligibilityLevel().getWeight()
                       * (results.get(i).getBaselineHealthScore() / 100.0);
            sumW += weights[i];
        }
        if (sumW <= 0) {
            sumW = n;
            for (int i = 0; i < n; i++) weights[i] = 1.0;
        }
        for (int i = 0; i < n; i++) weights[i] /= sumW;

        // === 各指标加权均值 ===
        double hrMean       = weightedMean(snapshots.stream().map(MeridianWindowSnapshot::getAvgHeartRate).collect(Collectors.toList()), weights);
        double spo2Mean     = weightedMean(snapshots.stream().map(MeridianWindowSnapshot::getAvgSpo2).collect(Collectors.toList()), weights);
        double rmssdMean    = weightedMean(snapshots.stream().map(MeridianWindowSnapshot::getHrvRmssd).collect(Collectors.toList()), weights);
        double stressMean   = weightedMean(snapshots.stream().map(MeridianWindowSnapshot::getAvgDeviceStressScore).collect(Collectors.toList()), weights);
        double fatigueMean  = weightedMean(snapshots.stream().map(MeridianWindowSnapshot::getAvgDeviceFatigueScore).collect(Collectors.toList()), weights);
        double recoveryMean = weightedMean(snapshots.stream().map(MeridianWindowSnapshot::getAvgDeviceRecoveryScore).collect(Collectors.toList()), weights);

        // === 各指标加权标准差 ===
        double hrStd     = weightedStd(snapshots.stream().map(MeridianWindowSnapshot::getAvgHeartRate).collect(Collectors.toList()), weights, hrMean);
        double spo2Std   = weightedStd(snapshots.stream().map(MeridianWindowSnapshot::getAvgSpo2).collect(Collectors.toList()), weights, spo2Mean);
        double rmssdStd  = weightedStd(snapshots.stream().map(MeridianWindowSnapshot::getHrvRmssd).collect(Collectors.toList()), weights, rmssdMean);

        // 废弃同类型旧版本，递增版本号
        int oldMaxVersion = baselineMapper.selectMaxVersion(ctx.getUserId(), ctx.getMeridianTimeSlot().name(),
                ctx.getTargetBaselineType().name());
        baselineMapper.invalidateByType(ctx.getUserId(), ctx.getMeridianTimeSlot().name(),
                ctx.getTargetBaselineType().name());

        UserMeridianBaseline baseline = new UserMeridianBaseline();
        baseline.setId(IdWorker.getId());
        baseline.setUserId(ctx.getUserId());
        baseline.setMeridianTimeSlot(ctx.getMeridianTimeSlot());
        baseline.setBaselineType(ctx.getTargetBaselineType());
        baseline.setVersion(oldMaxVersion + 1);
        baseline.setIsCurrent(1);
        baseline.setBasedOnDays(ctx.getCandidateDayCount());
        baseline.setDataStartDate(ctx.getDataStartDate());
        baseline.setDataEndDate(ctx.getDataEndDate());
        baseline.setHrMean(round2(hrMean));
        baseline.setHrStd(round2(hrStd));
        baseline.setHrLowerBound(round2(hrMean - 2 * hrStd));
        baseline.setHrUpperBound(round2(hrMean + 2 * hrStd));
        baseline.setSpo2Mean(round2(spo2Mean));
        baseline.setSpo2Std(round2(spo2Std));
        baseline.setSpo2LowerBound(round2(spo2Mean - 2 * spo2Std));
        baseline.setHrvRmssdMean(round3(rmssdMean));
        baseline.setHrvRmssdStd(round3(rmssdStd));
        baseline.setStressMean(round2(stressMean));
        baseline.setFatigueMean(round2(fatigueMean));
        baseline.setRecoveryMean(round2(recoveryMean));

        baselineMapper.insert(baseline);

        // 标记候选片段为已使用
        List<Long> snapshotIds = ctx.getEligibleSegments().stream()
                .map(BaselineCandidateSegment::getSnapshotId).collect(Collectors.toList());
        if (!snapshotIds.isEmpty()) {
            candidateSegmentMapper.markAsUsedInBaseline(snapshotIds);
        }

        return baseline;
    }

    /**
     * 构建通用参考基线（不依赖个人历史数据，使用医学参考值）
     * 各时辰通用参考值由常量定义，未来可迁移至 meridian_rule_config 表
     */
    private UserMeridianBaseline buildGeneralReferenceBaseline(Long userId,
                                                                MeridianTimeSlotEnum slot,
                                                                LocalDate buildDate) {
        // 先检查是否已存在生效的通用基线（避免重复创建）
        UserMeridianBaseline existing = baselineMapper.selectCurrentBaseline(
                userId, slot.name());
        if (existing != null && existing.getBaselineType() == BaselineTypeEnum.GENERAL_REFERENCE) {
            return existing;
        }

        double[] refValues = getGeneralReferenceValues(slot);
        double hrMean = refValues[0], hrStd = refValues[1];
        double spo2Mean = refValues[2], spo2Std = refValues[3];
        double rmssdMean = refValues[4], rmssdStd = refValues[5];

        int oldVersion = baselineMapper.selectMaxVersion(userId, slot.name(),
                BaselineTypeEnum.GENERAL_REFERENCE.name());
        baselineMapper.invalidateByType(userId, slot.name(), BaselineTypeEnum.GENERAL_REFERENCE.name());

        UserMeridianBaseline baseline = new UserMeridianBaseline();
        baseline.setId(IdWorker.getId());
        baseline.setUserId(userId);
        baseline.setMeridianTimeSlot(slot);
        baseline.setBaselineType(BaselineTypeEnum.GENERAL_REFERENCE);
        baseline.setVersion(oldVersion + 1);
        baseline.setIsCurrent(1);
        baseline.setBasedOnDays(0);
        baseline.setDataStartDate(buildDate);
        baseline.setDataEndDate(buildDate);
        baseline.setHrMean(hrMean);
        baseline.setHrStd(hrStd);
        baseline.setHrLowerBound(round2(hrMean - 2 * hrStd));
        baseline.setHrUpperBound(round2(hrMean + 2 * hrStd));
        baseline.setSpo2Mean(spo2Mean);
        baseline.setSpo2Std(spo2Std);
        baseline.setSpo2LowerBound(round2(spo2Mean - 2 * spo2Std));
        baseline.setHrvRmssdMean(rmssdMean);
        baseline.setHrvRmssdStd(rmssdStd);
        baseline.setStressMean(50.0);
        baseline.setFatigueMean(50.0);
        baseline.setRecoveryMean(60.0);
        baseline.setRemark("通用医学参考基线，尚无足够个人历史数据");

        baselineMapper.insert(baseline);
        return baseline;
    }

    /**
     * 各时辰通用参考生理值
     * 返回 [hrMean, hrStd, spo2Mean, spo2Std, rmssdMean, rmssdStd]
     * 夜间时辰：心率偏低，HRV RMSSD 偏高
     * 日间时辰：心率正常，HRV RMSSD 适中
     */
    private double[] getGeneralReferenceValues(MeridianTimeSlotEnum slot) {
        return switch (slot) {
            case ZI, CHOU, YIN  -> new double[]{62.0, 8.0, 98.0, 1.2, 42.0, 15.0};
            case MAO             -> new double[]{68.0, 9.0, 98.0, 1.2, 35.0, 12.0};
            case CHEN            -> new double[]{72.0, 10.0, 97.5, 1.3, 30.0, 11.0};
            case SI              -> new double[]{74.0, 10.0, 97.5, 1.3, 28.0, 11.0};
            case WU              -> new double[]{75.0, 10.0, 97.5, 1.3, 27.0, 10.0};
            case WEI             -> new double[]{73.0, 10.0, 97.5, 1.3, 28.0, 11.0};
            case SHEN            -> new double[]{74.0, 10.0, 97.5, 1.3, 28.0, 11.0};
            case YOU             -> new double[]{72.0, 9.0, 97.5, 1.2, 30.0, 11.0};
            case XU              -> new double[]{70.0, 9.0, 97.8, 1.2, 33.0, 12.0};
            case HAI             -> new double[]{67.0, 8.0, 98.0, 1.2, 37.0, 13.0};
        };
    }

    /**
     * 更新或初始化 meridian_model_progress
     */
    private void updateModelProgress(Long userId, MeridianTimeSlotEnum slot,
                                      BaselineTypeEnum baselineType, Long baselineId,
                                      LocalDate buildDate, int candidateDays) {
        MeridianModelProgress progress = progressMapper.selectByUserAndSlot(userId, slot.name());
        boolean isNew = false;
        if (progress == null) {
            progress = new MeridianModelProgress();
            progress.setId(IdWorker.getId());
            progress.setUserId(userId);
            progress.setMeridianTimeSlot(slot);
            progress.setAccumulatedEligibleDays(0);
            progress.setAccumulatedHighQualityDays(0);
            progress.setPersonalHealthyBaselineReady(0);
            progress.setPersonalStableBaselineReady(0);
            progress.setConsecutiveStableDays(0);
            progress.setModelMaturityPercent(0.0);
            isNew = true;
        }

        progress.setCurrentBaselineType(baselineType.name());
        progress.setCurrentBaselineId(baselineId);
        progress.setLastBaselineUpdateDate(buildDate);

        if (baselineType == BaselineTypeEnum.PERSONAL_HEALTHY) {
            progress.setPersonalHealthyBaselineReady(1);
            progress.setPersonalStableBaselineReady(1);
            progress.setAccumulatedHighQualityDays(
                    Math.max(progress.getAccumulatedHighQualityDays(), candidateDays));
        } else if (baselineType == BaselineTypeEnum.PERSONAL_STABLE) {
            progress.setPersonalStableBaselineReady(1);
        }

        if (candidateDays > 0) {
            progress.setAccumulatedEligibleDays(
                    Math.max(progress.getAccumulatedEligibleDays(), candidateDays));
        }

        // 成熟度百分比：以 BASELINE_MIN_DAYS(7天) 为满分基准
        double maturity = Math.min(
                (double) progress.getAccumulatedEligibleDays() / MeridianConstants.BASELINE_MIN_DAYS * 100, 100.0);
        if (progress.getPersonalHealthyBaselineReady() == 1) {
            maturity = Math.max(maturity, 80.0);
        } else if (progress.getPersonalStableBaselineReady() == 1) {
            maturity = Math.max(maturity, 50.0);
        }
        progress.setModelMaturityPercent(round2(maturity));

        if (isNew) {
            progressMapper.insert(progress);
        } else {
            progressMapper.updateById(progress);
        }
    }

    /** 加权均值（跳过 null 值）*/
    private double weightedMean(List<Double> values, double[] weights) {
        double sumWV = 0, sumW = 0;
        for (int i = 0; i < values.size(); i++) {
            Double v = values.get(i);
            if (v == null) continue;
            sumWV += weights[i] * v;
            sumW  += weights[i];
        }
        return sumW > 0 ? sumWV / sumW : 0;
    }

    /** 加权标准差 */
    private double weightedStd(List<Double> values, double[] weights, double mean) {
        double sumWV2 = 0, sumW = 0;
        for (int i = 0; i < values.size(); i++) {
            Double v = values.get(i);
            if (v == null) continue;
            double diff = v - mean;
            sumWV2 += weights[i] * diff * diff;
            sumW   += weights[i];
        }
        return sumW > 0 ? Math.sqrt(sumWV2 / sumW) : 0;
    }

    private double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private double round3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}
