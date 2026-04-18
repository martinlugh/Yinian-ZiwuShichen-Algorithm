package com.yinian.ziwushichen.service.impl;

import com.yinian.ziwushichen.common.enums.ActivitySceneEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.dto.ActivitySceneClassifyInput;
import com.yinian.ziwushichen.domain.dto.ActivitySceneResult;
import com.yinian.ziwushichen.service.ActivitySceneService;
import org.springframework.stereotype.Service;

/**
 * 活动场景识别服务实现
 *
 * 分类优先级（从高到低）：
 *   1. 夜间睡眠 / 扰动恢复（夜间时辰 + 低 HR + 低步数）
 *   2. 午休小睡（午时/未时 + 低 HR + 低步数）
 *   3. 剧烈运动（HR > 145）
 *   4. 中度运动（HR > 115 或 高步数+高卡路里）
 *   5. 运动后恢复（HR 偏高但步数少、恢复分高）
 *   6. 刚醒静息（清晨时辰 + HR 轻度偏高 + 步数极少）
 *   7. 轻度活动（HR 90-115 或 步数 40-200）
 *   8. 静息（其余情况兜底）
 */
@Service
public class ActivitySceneServiceImpl implements ActivitySceneService {

    // ===== 心率分级阈值（bpm）=====
    /** 静息心率上限；超过此值认为有活动激活迹象 */
    private static final int HR_REST_MAX = 90;
    /** 轻度活动心率上限；超过此值认为进入中度活动 */
    private static final int HR_LIGHT_MAX = 115;
    /** 中度运动心率上限；超过此值认为进入剧烈运动 */
    private static final int HR_INTENSE_MIN = 145;
    /** 夜间睡眠期典型心率上限 */
    private static final int HR_SLEEP_MAX = 75;
    /** 午休场景心率上限 */
    private static final int HR_NAP_MAX = 78;
    /** 刚醒静息心率上限（略高于静息，交感初始激活）*/
    private static final int HR_WAKE_REST_MAX = 88;
    /** 运动后恢复判定：HR 高于静息但低于轻度活动上限，且步数少 */
    private static final int HR_POST_ACTIVITY_MIN = HR_REST_MAX;

    // ===== 步数分级阈值（每采集周期内步数）=====
    /** 视为静息/睡眠的步数上限 */
    private static final int STEP_SEDENTARY_MAX = 20;
    /** 轻度活动步数下限 */
    private static final int STEP_LIGHT_MIN = 40;
    /** 轻度活动步数上限 */
    private static final int STEP_LIGHT_MAX = 200;
    /** 中度运动步数下限 */
    private static final int STEP_MODERATE_MIN = 200;

    // ===== 卡路里阈值（kcal / 5分钟采集周期，对应约 10 kcal/min）=====
    /** 中度运动卡路里下限（以5分钟周期计）*/
    private static final double CALORIE_MODERATE_MIN = 25.0;

    // ===== 设备评分阈值 =====
    /** 低压力状态上限 */
    private static final double STRESS_LOW_MAX = 40.0;
    /** 高压力判定下限 */
    private static final double STRESS_HIGH_MIN = 65.0;
    /** 高恢复评分下限（表明休息充分）*/
    private static final double RECOVERY_HIGH_MIN = 65.0;
    /** 扰动恢复判定：恢复分低 + 压力高 */
    private static final double RECOVERY_DISTURBED_MAX = 45.0;

    @Override
    public ActivitySceneResult classify(ActivitySceneClassifyInput input) {
        int    hr       = input.getHeartRate();
        int    steps    = input.getStepCount()        != null ? input.getStepCount()        : 0;
        double calorie  = input.getCalorieBurn()      != null ? input.getCalorieBurn()      : 0.0;
        double stress   = input.getDeviceStressScore()  != null ? input.getDeviceStressScore()  : 50.0;
        double recovery = input.getDeviceRecoveryScore() != null ? input.getDeviceRecoveryScore() : 50.0;
        double fatigue  = input.getDeviceFatigueScore()  != null ? input.getDeviceFatigueScore()  : 50.0;
        MeridianTimeSlotEnum slot = input.getMeridianTimeSlot();

        // === 1. 夜间睡眠场景（ZI/CHOU/YIN 时辰）===
        if (isNightSlot(slot) && hr <= HR_SLEEP_MAX && steps <= STEP_SEDENTARY_MAX) {
            if (recovery < RECOVERY_DISTURBED_MAX || stress > STRESS_HIGH_MIN) {
                // 恢复分极低 + 压力高 → 扰动恢复
                return buildResult(ActivitySceneEnum.DISTURBED_RECOVERY, 0.80,
                        "夜间时辰，心率正常但恢复分低(%.0f)且压力高(%.0f)，睡眠质量差".formatted(recovery, stress),
                        hrLevel(hr), "SEDENTARY");
            }
            // 正常睡眠
            return buildResult(ActivitySceneEnum.SLEEPING, 0.90,
                    "夜间时辰，心率低(%d bpm)，步数极少(%d)，判断为睡眠".formatted(hr, steps),
                    hrLevel(hr), "SEDENTARY");
        }

        // === 2. 午休小睡（WU/WEI 时辰，HR 低，步数极少）===
        if (isDaytimeNapSlot(slot) && hr <= HR_NAP_MAX && steps <= STEP_SEDENTARY_MAX && fatigue < 50.0) {
            return buildResult(ActivitySceneEnum.NAP, 0.75,
                    "午休时辰，心率(%d bpm)低且步数极少，判断为午休小睡".formatted(hr),
                    hrLevel(hr), "SEDENTARY");
        }

        // === 3. 刚醒静息（清晨 MAO/CHEN 时辰，HR 略高，步数极少）===
        if (isMorningSlot(slot) && hr > HR_REST_MAX && hr <= HR_WAKE_REST_MAX && steps <= STEP_SEDENTARY_MAX) {
            return buildResult(ActivitySceneEnum.WAKE_REST, 0.70,
                    "清晨时辰，心率轻度偏高(%d bpm)但步数极少，判断为刚醒静息状态".formatted(hr),
                    hrLevel(hr), "SEDENTARY");
        }

        // === 4. 剧烈运动 ===
        if (hr >= HR_INTENSE_MIN) {
            return buildResult(ActivitySceneEnum.INTENSE_EXERCISE, 0.92,
                    "心率极高(%d bpm)，判断为剧烈运动".formatted(hr),
                    "HIGH", "INTENSE");
        }

        // === 5. 中度运动（HR 偏高，或步数+卡路里联合判断）===
        if (hr > HR_LIGHT_MAX || (steps >= STEP_MODERATE_MIN && calorie >= CALORIE_MODERATE_MIN)) {
            return buildResult(ActivitySceneEnum.MODERATE_EXERCISE, 0.85,
                    "心率(%d bpm)偏高或步数(%d)达到中度运动标准，判断为中度运动".formatted(hr, steps),
                    hrLevel(hr), "MODERATE");
        }

        // === 6. 运动后恢复（HR仍偏高，步数已下降，恢复分高）===
        if (hr >= HR_POST_ACTIVITY_MIN && hr <= HR_LIGHT_MAX && steps <= STEP_LIGHT_MIN && recovery >= RECOVERY_HIGH_MIN) {
            return buildResult(ActivitySceneEnum.POST_ACTIVITY_RECOVERY, 0.72,
                    "心率偏高(%d bpm)但步数(%d)已减少，恢复分高(%.0f)，判断为运动后恢复".formatted(hr, steps, recovery),
                    hrLevel(hr), "LIGHT");
        }

        // === 7. 轻度活动 ===
        if (hr > HR_REST_MAX || (steps >= STEP_LIGHT_MIN && steps < STEP_LIGHT_MAX)) {
            return buildResult(ActivitySceneEnum.LIGHT_ACTIVITY, 0.82,
                    "心率(%d bpm)或步数(%d)达到轻度活动标准".formatted(hr, steps),
                    hrLevel(hr), "LIGHT");
        }

        // === 8. 默认静息 ===
        return buildResult(ActivitySceneEnum.RESTING, 0.88,
                "心率(%d bpm)正常，步数(%d)少，判断为静息状态".formatted(hr, steps),
                hrLevel(hr), "SEDENTARY");
    }

    /** 组装 ActivitySceneResult */
    private ActivitySceneResult buildResult(ActivitySceneEnum scene, double confidence,
                                             String reason, String hrLevel, String intensityLevel) {
        return ActivitySceneResult.builder()
                .activityScene(scene)
                .sceneConfidence(confidence)
                .baselineEligible(scene.isBaselineEligible())
                .classifyReason(reason)
                .hrLevel(hrLevel)
                .activityIntensityLevel(intensityLevel)
                .build();
    }

    /** 判断是否为夜间时辰（ZI/CHOU/YIN，23:00-05:00）*/
    private boolean isNightSlot(MeridianTimeSlotEnum slot) {
        return slot == MeridianTimeSlotEnum.ZI
                || slot == MeridianTimeSlotEnum.CHOU
                || slot == MeridianTimeSlotEnum.YIN;
    }

    /** 判断是否为清晨时辰（MAO/CHEN，05:00-09:00）*/
    private boolean isMorningSlot(MeridianTimeSlotEnum slot) {
        return slot == MeridianTimeSlotEnum.MAO || slot == MeridianTimeSlotEnum.CHEN;
    }

    /** 判断是否为午间时辰（WU/WEI，11:00-15:00，适合午休）*/
    private boolean isDaytimeNapSlot(MeridianTimeSlotEnum slot) {
        return slot == MeridianTimeSlotEnum.WU || slot == MeridianTimeSlotEnum.WEI;
    }

    /** 将心率映射为文字分级标签 */
    private String hrLevel(int hr) {
        if (hr < 50)  return "LOW";
        if (hr < 70)  return "NORMAL_LOW";
        if (hr <= HR_REST_MAX) return "NORMAL";
        if (hr <= HR_LIGHT_MAX) return "ELEVATED";
        if (hr < HR_INTENSE_MIN) return "HIGH";
        return "VERY_HIGH";
    }
}
