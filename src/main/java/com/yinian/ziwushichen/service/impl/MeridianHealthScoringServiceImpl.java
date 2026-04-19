package com.yinian.ziwushichen.service.impl;

import com.yinian.ziwushichen.common.enums.ActivitySceneEnum;
import com.yinian.ziwushichen.common.enums.BaselineTypeEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.dto.*;
import com.yinian.ziwushichen.domain.entity.UserMeridianBaseline;
import com.yinian.ziwushichen.domain.vo.SlotRuleConfigVO;
import com.yinian.ziwushichen.service.MeridianHealthScoringService;
import com.yinian.ziwushichen.util.PhysioCalculatorUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 子午时辰健康评分服务实现
 *
 * 评分维度计算策略：
 *   loadScore         = 100 − 压力疲劳负荷(0-70) − 活动量负荷(0-30)
 *   recoveryScore     = 设备恢复贡献(0-50) + HRV贡献(0-30) + 疲劳反向贡献(0-20)
 *   oxygenScore       = 基于平均/最低血氧分段线性映射
 *   rhythmMatchScore  = 心率匹配(60%) + HRV期望匹配(40%)，参考值按时辰差异化
 *   deviationScore    = 100 − 加权Z分偏离 * 20（心率/血氧/RMSSD对基线）
 *   confidenceScore   = 基线类型系数(30) + 完整度(35) + 窗口时长(20) + 有效点数(15)
 *   overallScore      = 五维度加权汇总（权重来自 SlotRuleConfigVO）
 */
@Service
public class MeridianHealthScoringServiceImpl implements MeridianHealthScoringService {

    // ===== 严重异常硬性阈值（触发直接红色预警）=====
    private static final double SPO2_CRITICAL       = 90.0;
    private static final int    HR_EXTREME_HIGH     = 200;
    private static final int    HR_EXTREME_LOW      = 35;
    private static final double RMSSD_EXTREME_LOW   = 5.0;
    private static final double STRESS_EXTREME      = 90.0;
    private static final double RECOVERY_EXTREME_LOW = 15.0;

    @Override
    public ScoringResult score(ScoringInput input) {
        WindowAggregateData data     = input.getWindowData();
        UserMeridianBaseline baseline = input.getBaseline();
        ActivitySceneResult  scene   = input.getActivitySceneResult();
        TimeWindowContext    ctx     = input.getTimeWindowContext();
        SlotRuleConfigVO     cfg     = input.getSlotRuleConfig();
        MeridianTimeSlotEnum slot    = ctx.getMeridianTimeSlot();

        List<String> drivers             = new ArrayList<>();
        List<String> criticalAbnorms     = new ArrayList<>();

        // === 检测严重异常 ===
        detectCriticalAbnormalities(data, criticalAbnorms, cfg);

        // === 各维度评分 ===
        double load      = calcLoadScore(data, slot, scene, drivers);
        double recovery  = calcRecoveryScore(data, baseline, drivers);
        double oxygen    = calcOxygenScore(data, cfg, drivers, criticalAbnorms);
        double rhythm    = calcRhythmMatchScore(data, slot, scene, drivers);
        double deviation = calcBaselineDeviationScore(data, baseline, drivers);
        double confidence = calcConfidenceScore(data, baseline, ctx);

        // === 综合评分（加权汇总）===
        double overall = PhysioCalculatorUtil.clamp(
                load      * cfg.getWeightLoad()
              + recovery  * cfg.getWeightRecovery()
              + oxygen    * cfg.getWeightOxygen()
              + rhythm    * cfg.getWeightRhythm()
              + deviation * cfg.getWeightBaseline(),
                0, 100);

        // 情绪修正（来自最近一次情绪状态，轻度影响综合分）
        // 此修正在综合分上叠加，不影响各维度子分
        overall = PhysioCalculatorUtil.clamp(overall, 0, 100);

        return ScoringResult.builder()
                .overallScore(round(overall))
                .loadScore(round(load))
                .recoveryHealthScore(round(recovery))
                .oxygenScore(round(oxygen))
                .rhythmMatchScore(round(rhythm))
                .baselineDeviationScore(round(deviation))
                .confidenceScore(round(confidence))
                .mainDrivers(drivers)
                .criticalAbnormalities(criticalAbnorms)
                .build();
    }

    // ========== 各维度计算 ==========

    /**
     * 负荷评分：100 − 压力疲劳综合负荷(70%) − 活动量负荷(30%)
     * 越低表示身体负担越重
     */
    private double calcLoadScore(WindowAggregateData data, MeridianTimeSlotEnum slot,
                                  ActivitySceneResult scene, List<String> drivers) {
        double stress  = safe(data.getAvgDeviceStressScore(),  50.0);
        double fatigue = safe(data.getAvgDeviceFatigueScore(), 50.0);

        // 压力+疲劳综合惩罚（0-70）
        double sfPenalty = (stress * 0.40 + fatigue * 0.40) * 0.875;  // 0-70

        // 活动量负荷（0-30）
        double actPenalty = calcActivityLoadPenalty(data, slot, scene) * 0.30;

        if (stress > 65) drivers.add("压力偏高（" + (int) stress + "分）");
        if (fatigue > 70) drivers.add("疲劳偏高（" + (int) fatigue + "分）");

        return PhysioCalculatorUtil.clamp(100 - sfPenalty - actPenalty, 0, 100);
    }

    /** 活动量负荷因子（0-100 scale，后乘以0.30）*/
    private double calcActivityLoadPenalty(WindowAggregateData data, MeridianTimeSlotEnum slot,
                                            ActivitySceneResult scene) {
        int    steps  = data.getTotalStepCount()   != null ? data.getTotalStepCount()   : 0;
        double cal    = data.getTotalCalorieBurn() != null ? data.getTotalCalorieBurn() : 0.0;
        double rawLoad = (Math.min(steps / 80.0, 50) + Math.min(cal / 8.0, 50)) / 2;

        double multiplier = switch (scene.getActivityScene()) {
            case RESTING, SLEEPING, NAP          -> 0.15;
            case WAKE_REST, LIGHT_ACTIVITY       -> 0.45;
            case POST_ACTIVITY_RECOVERY, POST_MEAL -> 0.65;
            case MODERATE_EXERCISE               -> 0.80;
            case INTENSE_EXERCISE                -> 1.00;
            default                              -> 0.55;
        };
        // 夜间时辰高活动惩罚加重
        if (isNightSlot(slot)) multiplier = Math.min(multiplier * 1.5, 1.0);
        return rawLoad * multiplier;
    }

    /**
     * 恢复健康评分：设备恢复贡献 + HRV贡献 + 疲劳反向贡献
     */
    private double calcRecoveryScore(WindowAggregateData data, UserMeridianBaseline baseline,
                                      List<String> drivers) {
        double recovery = safe(data.getAvgDeviceRecoveryScore(), 50.0);
        double fatigue  = safe(data.getAvgDeviceFatigueScore(),  50.0);
        double rmssd    = safe(data.getAvgRmssd(), -1.0);

        double recoveryComponent = recovery * 0.50;
        double fatigueComponent  = (100 - fatigue) * 0.20;
        double hrvComponent;

        if (rmssd > 0) {
            double baseRmssd = (baseline != null && baseline.getHrvRmssdMean() != null)
                    ? baseline.getHrvRmssdMean() : 28.0;
            double ratio = rmssd / baseRmssd;
            if (ratio >= 1.0) {
                hrvComponent = 30.0;
            } else if (ratio >= 0.6) {
                hrvComponent = 30.0 * (ratio - 0.6) / 0.4;
            } else {
                hrvComponent = 0.0;
                drivers.add("HRV偏低（RMSSD " + (int) rmssd + "ms）");
            }
        } else {
            // 无HRV数据时给中等分
            hrvComponent = 15.0;
        }

        if (recovery < 45) drivers.add("恢复评分偏低（" + (int) recovery + "分）");
        return PhysioCalculatorUtil.clamp(recoveryComponent + fatigueComponent + hrvComponent, 0, 100);
    }

    /**
     * 血氧评分：分段线性映射
     * ≥98 → 100；95-98 → 70-100；90-95 → 30-70；<90 → <30（严重异常另行标记）
     */
    private double calcOxygenScore(WindowAggregateData data, SlotRuleConfigVO cfg,
                                    List<String> drivers, List<String> criticals) {
        double avg = safe(data.getAvgSpo2(), 98.0);
        double min = safe(data.getMinSpo2(), avg);

        double score;
        if (avg >= 98.0)      score = 100.0;
        else if (avg >= 95.0) score = 70 + (avg - 95.0) / 3.0 * 30;
        else if (avg >= 90.0) score = 30 + (avg - 90.0) / 5.0 * 40;
        else                  score = Math.max(0, 30 - (90.0 - avg) * 6);

        // 最低血氧额外惩罚
        if (min < 94.0) {
            double penalty = (94.0 - min) * 5;
            score -= penalty;
            if (min < cfg.getSpo2AlertThreshold()) {
                drivers.add("血氧下降（最低" + String.format("%.1f", min) + "%）");
            }
        }
        return PhysioCalculatorUtil.clamp(score, 0, 100);
    }

    /**
     * 节律匹配评分：当前生理节律与时辰期望的吻合程度
     * 心率匹配(60%) + HRV期望匹配(40%)
     */
    private double calcRhythmMatchScore(WindowAggregateData data, MeridianTimeSlotEnum slot,
                                         ActivitySceneResult scene, List<String> drivers) {
        double avgHr = safe(data.getAvgHeartRate(), 75.0);
        double rmssd = safe(data.getAvgRmssd(), 0.0);

        int[] hrRange = expectedHrRange(slot, scene.getActivityScene());
        double hrMatch = rangeMatchScore(avgHr, hrRange[0], hrRange[1]);

        if (hrMatch < 60) {
            if (avgHr > hrRange[1]) drivers.add("心率偏高（" + (int) avgHr + "bpm）");
            else                    drivers.add("心率偏低（" + (int) avgHr + "bpm）");
        }

        double expRmssd = expectedRmssd(slot);
        double rmssdMatch;
        if (rmssd <= 0) {
            rmssdMatch = 50.0;
        } else {
            double ratio = rmssd / expRmssd;
            if (ratio >= 0.75 && ratio <= 1.6) rmssdMatch = 100.0;
            else if (ratio < 0.75)              rmssdMatch = PhysioCalculatorUtil.clamp(100 - (0.75 - ratio) * 250, 0, 100);
            else                                rmssdMatch = PhysioCalculatorUtil.clamp(100 - (ratio - 1.6) * 50, 50, 100);
        }

        return PhysioCalculatorUtil.clamp(hrMatch * 0.60 + rmssdMatch * 0.40, 0, 100);
    }

    /**
     * 基线偏差评分：基于Z分的多维偏离综合
     * 每个标准差偏离扣 20 分，三维度加权平均后映射到 0-100
     */
    private double calcBaselineDeviationScore(WindowAggregateData data, UserMeridianBaseline baseline,
                                               List<String> drivers) {
        if (baseline == null) return 65.0;  // 无基线时给中偏低分（不确定但不惩罚）

        double totalZ = 0;
        int dim = 0;

        // 心率Z分
        if (data.getAvgHeartRate() != null && baseline.getHrMean() != null
                && baseline.getHrStd() != null && baseline.getHrStd() > 0) {
            double z = Math.abs(data.getAvgHeartRate() - baseline.getHrMean()) / baseline.getHrStd();
            totalZ += z;
            dim++;
            if (z > 2) drivers.add("心率明显偏离个人基线（Z=" + String.format("%.1f", z) + "）");
        }

        // 血氧Z分
        if (data.getAvgSpo2() != null && baseline.getSpo2Mean() != null
                && baseline.getSpo2Std() != null && baseline.getSpo2Std() > 0) {
            double z = Math.abs(data.getAvgSpo2() - baseline.getSpo2Mean()) / baseline.getSpo2Std();
            totalZ += z;
            dim++;
            if (z > 2) drivers.add("血氧偏离个人基线（Z=" + String.format("%.1f", z) + "）");
        }

        // RMSSD Z分
        if (data.getAvgRmssd() != null && data.getAvgRmssd() > 0
                && baseline.getHrvRmssdMean() != null && baseline.getHrvRmssdStd() != null
                && baseline.getHrvRmssdStd() > 0) {
            double z = Math.abs(data.getAvgRmssd() - baseline.getHrvRmssdMean()) / baseline.getHrvRmssdStd();
            totalZ += z;
            dim++;
        }

        if (dim == 0) return 65.0;
        double avgZ = totalZ / dim;
        return PhysioCalculatorUtil.clamp(100 - avgZ * 20, 0, 100);
    }

    /**
     * 置信度评分：反映评估结果的可信程度
     * 受基线类型(30) + 数据完整度(35) + 窗口时长(20) + 有效点数(15) 影响
     */
    private double calcConfidenceScore(WindowAggregateData data, UserMeridianBaseline baseline,
                                        TimeWindowContext ctx) {
        double baselineFactor;
        if (baseline == null) {
            baselineFactor = 0.0;
        } else {
            baselineFactor = switch (baseline.getBaselineType()) {
                case PERSONAL_HEALTHY  -> 1.00;
                case PERSONAL_STABLE   -> 0.75;
                case GENERAL_REFERENCE -> 0.45;
            };
        }

        double completeness  = PhysioCalculatorUtil.clamp(data.getDataCompleteness(), 0, 1);
        double windowFactor  = PhysioCalculatorUtil.clamp(ctx.getAccumulatedWindowMinutes() / 30.0, 0, 1);
        double pointsFactor  = PhysioCalculatorUtil.clamp(data.getValidDataPointCount() / 12.0, 0, 1);

        return PhysioCalculatorUtil.clamp(
                baselineFactor * 30 + completeness * 35 + windowFactor * 20 + pointsFactor * 15,
                0, 100);
    }

    /** 检测严重异常（不可逆触发直接红色预警的生理指标越界）*/
    private void detectCriticalAbnormalities(WindowAggregateData data, List<String> criticals,
                                              SlotRuleConfigVO cfg) {
        if (data.getMinSpo2() != null && data.getMinSpo2() < SPO2_CRITICAL) {
            criticals.add("血氧危急（最低" + String.format("%.1f", data.getMinSpo2()) + "%，低于" + (int) SPO2_CRITICAL + "%）");
        }
        if (data.getMaxHeartRate() != null && data.getMaxHeartRate() > HR_EXTREME_HIGH) {
            criticals.add("心率极值（最高" + data.getMaxHeartRate().intValue() + "bpm，超过" + HR_EXTREME_HIGH + "bpm）");
        }
        if (data.getMinHeartRate() != null && data.getMinHeartRate() < HR_EXTREME_LOW) {
            criticals.add("心率极低（最低" + data.getMinHeartRate().intValue() + "bpm，低于" + HR_EXTREME_LOW + "bpm）");
        }
        if (data.getAvgRmssd() != null && data.getAvgRmssd() > 0 && data.getAvgRmssd() < RMSSD_EXTREME_LOW) {
            criticals.add("HRV极低（RMSSD " + String.format("%.1f", data.getAvgRmssd()) + "ms，可能存在心律异常）");
        }
        if (safe(data.getAvgDeviceStressScore(), 0.0) > STRESS_EXTREME
                && safe(data.getAvgDeviceRecoveryScore(), 100.0) < RECOVERY_EXTREME_LOW) {
            criticals.add("压力极高且恢复极差（压力" + data.getAvgDeviceStressScore().intValue()
                    + "分，恢复" + data.getAvgDeviceRecoveryScore().intValue() + "分）");
        }
    }

    // ========== 时辰期望值表 ==========

    /** 根据时辰和活动场景确定期望心率范围 [low, high] */
    private int[] expectedHrRange(MeridianTimeSlotEnum slot, ActivitySceneEnum scene) {
        if (isNightSlot(slot)) {
            return switch (scene) {
                case SLEEPING, NAP -> new int[]{48, 68};
                default            -> new int[]{52, 73};
            };
        }
        return switch (scene) {
            case RESTING, WAKE_REST       -> new int[]{58, 85};
            case LIGHT_ACTIVITY           -> new int[]{72, 105};
            case MODERATE_EXERCISE        -> new int[]{100, 145};
            case INTENSE_EXERCISE         -> new int[]{130, 185};
            case POST_ACTIVITY_RECOVERY   -> new int[]{72, 108};
            default                       -> new int[]{58, 90};
        };
    }

    /** 根据时辰确定期望 RMSSD（毫秒） */
    private double expectedRmssd(MeridianTimeSlotEnum slot) {
        return switch (slot) {
            case ZI, CHOU, YIN -> 40.0;
            case MAO, HAI      -> 33.0;
            case CHEN, XU      -> 28.0;
            case YOU           -> 30.0;
            default            -> 26.0;
        };
    }

    /** 值在 [low, high] 区间内得满分，超出区间线性扣分 */
    private double rangeMatchScore(double val, int low, int high) {
        if (val >= low && val <= high) return 100.0;
        double diff = val < low ? (low - val) : (val - high);
        return PhysioCalculatorUtil.clamp(100 - diff * 3.5, 0, 100);
    }

    private boolean isNightSlot(MeridianTimeSlotEnum slot) {
        return slot == MeridianTimeSlotEnum.ZI || slot == MeridianTimeSlotEnum.CHOU || slot == MeridianTimeSlotEnum.YIN;
    }

    private double safe(Double val, double def) { return val != null ? val : def; }
    private double round(double v) { return Math.round(v * 10.0) / 10.0; }
}
