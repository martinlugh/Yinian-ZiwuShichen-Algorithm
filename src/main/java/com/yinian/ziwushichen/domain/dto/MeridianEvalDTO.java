package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.ActivitySceneEnum;
import com.yinian.ziwushichen.common.enums.EmotionStateEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 时辰评估内部数据传输对象
 * 在服务层之间传递已解析和预处理的评估输入数据
 * 与Request的区别：DTO已完成枚举解析、时辰归属确认和数据隔离校验
 */
@Data
public class MeridianEvalDTO {

    /** 用户ID */
    private Long userId;

    // ===== 生命体征数据 =====
    /** 心率（bpm）*/
    private Integer heartRate;

    /** 血氧饱和度（%）*/
    private Double spo2;

    /**
     * RR间期列表（毫秒）
     * 已从JSON字符串解析为List，保证至少MIN_RR_INTERVALS_COUNT个有效值
     */
    private List<Double> rrIntervals;

    /** 情绪状态 */
    private EmotionStateEnum emotionState;

    /** 设备压力评分 */
    private Double deviceStressScore;

    /** 设备疲劳评分 */
    private Double deviceFatigueScore;

    /** 设备恢复评分 */
    private Double deviceRecoveryScore;

    // ===== 活动数据 =====
    /** 步数 */
    private Integer stepCount;

    /** 卡路里消耗 */
    private Double calorieBurn;

    /** 活动场景（已识别）*/
    private ActivitySceneEnum activityScene;

    // ===== 时间与时辰 =====
    /** 采集时间 */
    private LocalDateTime measureTime;

    /** 已确认所属时辰（经过隔离规则校验）*/
    private MeridianTimeSlotEnum meridianTimeSlot;

    // ===== 基线上下文 =====
    /** 本次评估使用的基线ID */
    private Long activeBaselineId;

    /** 本次评估使用的基线类型名称 */
    private String activeBaselineType;

    // ===== 预计算中间值（供算法层使用）=====
    /** RMSSD（已计算，毫秒）*/
    private Double computedRmssd;

    /** SDNN（已计算，毫秒）*/
    private Double computedSdnn;

    /** 历史均值心率基线（来自baseline）*/
    private Double baselineHrMean;

    /** 历史均值血氧基线 */
    private Double baselineSpo2Mean;

    /** 历史均值RMSSD基线 */
    private Double baselineHrvRmssdMean;
}
