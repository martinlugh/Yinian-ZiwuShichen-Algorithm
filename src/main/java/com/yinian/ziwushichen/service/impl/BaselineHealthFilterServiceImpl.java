package com.yinian.ziwushichen.service.impl;

import com.yinian.ziwushichen.common.enums.*;
import com.yinian.ziwushichen.domain.dto.BaselineFilterInput;
import com.yinian.ziwushichen.domain.dto.BaselineFilterResult;
import com.yinian.ziwushichen.service.BaselineHealthFilterService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 基线健康过滤服务实现
 *
 * 综合评分 = 0.30×生理稳定性 + 0.25×自主神经恢复 + 0.25×活动干扰 + 0.20×时辰合理性
 *
 * 等级划分：
 *   >= 80 → HIGH_QUALITY  （可贡献 PERSONAL_HEALTHY）
 *   >= 60 → ELIGIBLE      （可贡献 PERSONAL_STABLE）
 *   >= 40 → LOW_QUALITY   （不贡献个人基线，仅记录）
 *   <  40 → INELIGIBLE    （完全排除）
 */
@Service
public class BaselineHealthFilterServiceImpl implements BaselineHealthFilterService {

    // ===== 维度权重 =====
    private static final double W_PHYSIOLOGICAL  = 0.30;
    private static final double W_AUTONOMIC      = 0.25;
    private static final double W_ACTIVITY       = 0.25;
    private static final double W_TIMESLOT       = 0.20;

    // ===== 生理稳定性阈值 =====
    /** 心率变异系数（std/mean）上限；超出表示心率不稳定 */
    private static final double HR_CV_MAX            = 0.20;
    /** 血氧最低值安全下限 */
    private static final double SPO2_MIN_SAFE        = 94.0;
    /** 血氧最低值警告下限（低于此值直接 INELIGIBLE）*/
    private static final double SPO2_MIN_CRITICAL    = 90.0;
    /** HRV RMSSD 最低有效值（毫秒）*/
    private static final double HRV_RMSSD_MIN        = 10.0;
    /** HRV RMSSD 优质阈值 */
    private static final double HRV_RMSSD_GOOD       = 25.0;
    /** 最少有效心率数据点数量 */
    private static final int    MIN_VALID_HR_COUNT   = 6;
    /** 数据完整度最低要求 */
    private static final double MIN_COMPLETENESS     = 0.40;

    // ===== 自主神经/恢复状态阈值 =====
    private static final double RECOVERY_HIGH       = 65.0;
    private static final double RECOVERY_ACCEPTABLE = 45.0;
    private static final double STRESS_LOW          = 40.0;
    private static final double STRESS_HIGH         = 70.0;
    private static final double FATIGUE_LOW         = 40.0;
    private static final double FATIGUE_HIGH        = 75.0;

    // ===== 活动干扰阈值 =====
    /** 时辰内步数上限（超出则认为有较强运动干扰）*/
    private static final int    STEP_BASELINE_MAX       = 3000;
    /** 时辰内卡路里上限（kcal，超出则干扰评分下降）*/
    private static final double CALORIE_BASELINE_MAX    = 300.0;

    // ===== 时辰合理性：夜间时辰 HR 上限 =====
    private static final double NIGHT_SLOT_HR_MAX   = 78.0;
    /** 日间静息时辰 HR 上限 */
    private static final double DAYTIME_REST_HR_MAX = 95.0;

    @Override
    public BaselineFilterResult filter(BaselineFilterInput input) {
        List<String> rejectReasons = new ArrayList<>();

        // === 强制 INELIGIBLE 条件（任意一项触发则直接返回不合格）===
        if (isHardIneligible(input, rejectReasons)) {
            return BaselineFilterResult.builder()
                    .baselineEligibilityLevel(BaselineEligibilityLevelEnum.INELIGIBLE)
                    .baselineHealthScore(0.0)
                    .baselineRejectReasons(rejectReasons)
                    .baselineTypeUsed(null)
                    .confidenceLevel(ConfidenceLevelEnum.VERY_LOW)
                    .physiologicalStabilityScore(0.0)
                    .autonomicRecoveryScore(0.0)
                    .activityInterferenceScore(0.0)
                    .timeslotReasonablenessScore(0.0)
                    .build();
        }

        // === 四维度评分计算 ===
        double physScore    = calcPhysiologicalStabilityScore(input, rejectReasons);
        double autonomScore = calcAutonomicRecoveryScore(input, rejectReasons);
        double actScore     = calcActivityInterferenceScore(input, rejectReasons);
        double slotScore    = calcTimeslotReasonablenessScore(input, rejectReasons);

        double totalScore = physScore    * W_PHYSIOLOGICAL
                          + autonomScore * W_AUTONOMIC
                          + actScore     * W_ACTIVITY
                          + slotScore    * W_TIMESLOT;

        BaselineEligibilityLevelEnum level = determineLevel(totalScore);
        BaselineTypeEnum baselineType      = resolveBaselineType(level);
        ConfidenceLevelEnum confLevel      = ConfidenceLevelEnum.fromScore(totalScore);

        return BaselineFilterResult.builder()
                .baselineEligibilityLevel(level)
                .baselineHealthScore(totalScore)
                .baselineRejectReasons(rejectReasons.isEmpty() ? null : rejectReasons)
                .baselineTypeUsed(baselineType)
                .confidenceLevel(confLevel)
                .physiologicalStabilityScore(physScore)
                .autonomicRecoveryScore(autonomScore)
                .activityInterferenceScore(actScore)
                .timeslotReasonablenessScore(slotScore)
                .build();
    }

    /**
     * 检查强制不合格条件
     * 任意一项触发，该片段直接标记为 INELIGIBLE，不参与评分
     */
    private boolean isHardIneligible(BaselineFilterInput input, List<String> reasons) {
        boolean ineligible = false;

        // 数据完整度过低
        if (input.getDataCompleteness() == null || input.getDataCompleteness() < MIN_COMPLETENESS) {
            reasons.add("数据完整度(%.0f%%)低于最低要求(%.0f%%)".formatted(
                    safeDouble(input.getDataCompleteness()) * 100, MIN_COMPLETENESS * 100));
            ineligible = true;
        }

        // 有效心率数据点不足
        if (input.getValidHeartRateCount() == null || input.getValidHeartRateCount() < MIN_VALID_HR_COUNT) {
            reasons.add("有效心率数据点(%d)不足最低要求(%d)".formatted(
                    safeInt(input.getValidHeartRateCount()), MIN_VALID_HR_COUNT));
            ineligible = true;
        }

        // 血氧危急值
        if (input.getMinSpo2() != null && input.getMinSpo2() < SPO2_MIN_CRITICAL) {
            reasons.add("最低血氧(%.1f%%)低于危急阈值(%.1f%%)，数据异常排除".formatted(
                    input.getMinSpo2(), SPO2_MIN_CRITICAL));
            ineligible = true;
        }

        // 活动场景为 INTENSE_EXERCISE 或 MODERATE_EXERCISE
        if (input.getDominantActivityScene() != null) {
            ActivitySceneEnum scene = input.getDominantActivityScene();
            if (scene == ActivitySceneEnum.INTENSE_EXERCISE || scene == ActivitySceneEnum.MODERATE_EXERCISE) {
                reasons.add("主要活动场景为[" + scene.getDisplayName() + "]，存在明显运动干扰");
                ineligible = true;
            }
        }

        return ineligible;
    }

    /**
     * 维度1：生理稳定性评分（0-100）
     * 考量：心率变异系数、血氧最低值、HRV RMSSD
     */
    private double calcPhysiologicalStabilityScore(BaselineFilterInput input, List<String> warnings) {
        double score = 100.0;

        // 心率稳定性（基于 max-min 近似 CV）
        if (input.getAvgHeartRate() != null && input.getMaxHeartRate() != null && input.getMinHeartRate() != null
                && input.getAvgHeartRate() > 0) {
            double hrRange = input.getMaxHeartRate() - input.getMinHeartRate();
            double cv = hrRange / input.getAvgHeartRate();
            if (cv > HR_CV_MAX * 2) {
                score -= 30;
                warnings.add("心率波动过大（范围 %.0fbpm，CV近似值%.2f），稳定性低".formatted(hrRange, cv));
            } else if (cv > HR_CV_MAX) {
                score -= 15;
            }
        }

        // 血氧最低值
        if (input.getMinSpo2() != null) {
            if (input.getMinSpo2() < SPO2_MIN_SAFE) {
                double penalty = (SPO2_MIN_SAFE - input.getMinSpo2()) * 5;
                score -= Math.min(penalty, 30);
                warnings.add("最低血氧(%.1f%%)低于安全值(%.1f%%)".formatted(input.getMinSpo2(), SPO2_MIN_SAFE));
            }
        } else {
            score -= 10;
        }

        // HRV RMSSD
        if (input.getHrvRmssd() != null) {
            if (input.getHrvRmssd() < HRV_RMSSD_MIN) {
                score -= 25;
                warnings.add("HRV RMSSD(%.1fms)过低，自主神经活性差".formatted(input.getHrvRmssd()));
            } else if (input.getHrvRmssd() >= HRV_RMSSD_GOOD) {
                score = Math.min(score + 5, 100);
            }
        } else {
            score -= 10;
        }

        return Math.max(score, 0);
    }

    /**
     * 维度2：自主神经/恢复状态评分（0-100）
     * 考量：设备恢复分、压力分、疲劳分
     */
    private double calcAutonomicRecoveryScore(BaselineFilterInput input, List<String> warnings) {
        double score = 100.0;

        double recovery = safeDouble(input.getAvgDeviceRecoveryScore(), 50.0);
        double stress   = safeDouble(input.getAvgDeviceStressScore(),   50.0);
        double fatigue  = safeDouble(input.getAvgDeviceFatigueScore(),  50.0);

        // 恢复分贡献
        if (recovery >= RECOVERY_HIGH) {
            // 无扣分
        } else if (recovery >= RECOVERY_ACCEPTABLE) {
            score -= 15;
        } else {
            score -= 35;
            warnings.add("设备恢复评分(%.0f)偏低，自主神经恢复不足".formatted(recovery));
        }

        // 压力分惩罚
        if (stress > STRESS_HIGH) {
            score -= 30;
            warnings.add("设备压力评分(%.0f)过高，交感神经激活明显".formatted(stress));
        } else if (stress > STRESS_LOW + 20) {
            score -= 10;
        }

        // 疲劳分惩罚
        if (fatigue > FATIGUE_HIGH) {
            score -= 20;
            warnings.add("设备疲劳评分(%.0f)过高".formatted(fatigue));
        } else if (fatigue > FATIGUE_LOW + 20) {
            score -= 8;
        }

        return Math.max(score, 0);
    }

    /**
     * 维度3：活动干扰评分（0-100，100=无干扰）
     * 考量：活动场景、步数、卡路里
     */
    private double calcActivityInterferenceScore(BaselineFilterInput input, List<String> warnings) {
        double score = 100.0;

        // 场景评分
        if (input.getDominantActivityScene() != null) {
            ActivitySceneEnum scene = input.getDominantActivityScene();
            switch (scene) {
                case RESTING, SLEEPING, NAP -> score += 0;
                case WAKE_REST              -> score -= 5;
                case LIGHT_ACTIVITY         -> score -= 12;
                case POST_ACTIVITY_RECOVERY -> { score -= 25; warnings.add("场景为运动后恢复，HR偏高可能影响基线"); }
                case POST_MEAL              -> { score -= 20; warnings.add("场景为餐后，消化应激影响生理数据"); }
                case DISTURBED_RECOVERY     -> { score -= 30; warnings.add("场景为扰动恢复，数据质量差"); }
                default                     -> score -= 20;
            }
        }

        // 步数惩罚
        int steps = safeInt(input.getTotalStepCount());
        if (steps > STEP_BASELINE_MAX) {
            double penalty = Math.min(((double)(steps - STEP_BASELINE_MAX) / 1000) * 10, 30);
            score -= penalty;
            if (penalty >= 15) {
                warnings.add("时辰内步数(%d)超出基线候选步数上限(%d)".formatted(steps, STEP_BASELINE_MAX));
            }
        }

        // 卡路里惩罚
        double cal = safeDouble(input.getTotalCalorieBurn(), 0.0);
        if (cal > CALORIE_BASELINE_MAX) {
            score -= 20;
            warnings.add("时辰内卡路里消耗(%.0fkcal)超出基线候选上限(%.0fkcal)".formatted(cal, CALORIE_BASELINE_MAX));
        }

        return Math.max(score, 0);
    }

    /**
     * 维度4：时辰生理合理性评分（0-100）
     * 考量：该时辰期望的心率范围是否与实测吻合
     */
    private double calcTimeslotReasonablenessScore(BaselineFilterInput input, List<String> warnings) {
        double score = 100.0;
        MeridianTimeSlotEnum slot = input.getMeridianTimeSlot();
        double avgHr = safeDouble(input.getAvgHeartRate(), 75.0);

        if (isNightSlot(slot)) {
            // 夜间时辰：HR 应较低
            if (avgHr > NIGHT_SLOT_HR_MAX) {
                double excess = avgHr - NIGHT_SLOT_HR_MAX;
                score -= Math.min(excess * 2.5, 40);
                warnings.add("夜间时辰[%s]平均心率(%.0f)偏高，期望低于%.0fbpm".formatted(
                        slot.getDisplayName(), avgHr, NIGHT_SLOT_HR_MAX));
            }
        } else {
            // 日间时辰：HR 不应过高（基线候选要求相对静息）
            if (avgHr > DAYTIME_REST_HR_MAX) {
                double excess = avgHr - DAYTIME_REST_HR_MAX;
                score -= Math.min(excess * 2, 35);
                warnings.add("日间时辰[%s]平均心率(%.0f)偏高，基线候选期望低于%.0fbpm".formatted(
                        slot.getDisplayName(), avgHr, DAYTIME_REST_HR_MAX));
            }
        }

        // 数据完整度加成（高完整度给予少量奖励）
        double completeness = safeDouble(input.getDataCompleteness(), 0.5);
        if (completeness >= 0.80) {
            score = Math.min(score + 5, 100);
        }

        return Math.max(score, 0);
    }

    /** 根据综合得分确定合格等级 */
    private BaselineEligibilityLevelEnum determineLevel(double score) {
        if (score >= 80) return BaselineEligibilityLevelEnum.HIGH_QUALITY;
        if (score >= 60) return BaselineEligibilityLevelEnum.ELIGIBLE;
        if (score >= 40) return BaselineEligibilityLevelEnum.LOW_QUALITY;
        return BaselineEligibilityLevelEnum.INELIGIBLE;
    }

    /** 合格等级映射到可贡献的基线类型 */
    private BaselineTypeEnum resolveBaselineType(BaselineEligibilityLevelEnum level) {
        return switch (level) {
            case HIGH_QUALITY -> BaselineTypeEnum.PERSONAL_HEALTHY;
            case ELIGIBLE     -> BaselineTypeEnum.PERSONAL_STABLE;
            default           -> null;
        };
    }

    private boolean isNightSlot(MeridianTimeSlotEnum slot) {
        return slot == MeridianTimeSlotEnum.ZI
                || slot == MeridianTimeSlotEnum.CHOU
                || slot == MeridianTimeSlotEnum.YIN;
    }

    private double safeDouble(Double val) { return val != null ? val : 0.0; }
    private double safeDouble(Double val, double def) { return val != null ? val : def; }
    private int    safeInt(Integer val) { return val != null ? val : 0; }
}
