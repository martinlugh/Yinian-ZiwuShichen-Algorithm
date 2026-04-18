package com.yinian.ziwushichen.domain.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 时辰健康评估接口请求体
 * 接收可穿戴设备上传的原始数据，字段命名与设备SDK对齐
 * 所有字段均需通过@Valid校验后再进入业务逻辑
 */
@Data
public class MeridianEvalRequest {

    /** 用户ID（必填）*/
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /** 设备ID */
    @NotBlank(message = "设备ID不能为空")
    private String deviceId;

    // ===== 生命体征输入字段 =====

    /**
     * 心率（bpm）
     * 范围：20-300
     */
    @NotNull(message = "心率不能为空")
    @Min(value = 20, message = "心率最小值为20bpm")
    @Max(value = 300, message = "心率最大值为300bpm")
    private Integer heartRate;

    /**
     * 血氧饱和度（%）
     * 范围：50-100（低于50视为设备异常）
     */
    @NotNull(message = "血氧饱和度不能为空")
    @DecimalMin(value = "50.0", message = "血氧最小值为50%")
    @DecimalMax(value = "100.0", message = "血氧最大值为100%")
    private Double spo2;

    /**
     * RR间期列表（毫秒）
     * 至少需要1个值（评估质量以数量为准）
     * 空列表视为HRV数据缺失，降低置信度
     */
    private List<@DecimalMin(value = "200.0", message = "RR间期最小值200ms")
                 @DecimalMax(value = "3000.0", message = "RR间期最大值3000ms") Double> rrIntervals;

    /**
     * 情绪状态（枚举字符串，对应EmotionStateEnum）
     * 缺省为UNKNOWN，不参与情绪修正
     */
    private String emotionState;

    /**
     * 设备压力评分（0-100）
     */
    @DecimalMin(value = "0.0", message = "设备压力评分最小值为0")
    @DecimalMax(value = "100.0", message = "设备压力评分最大值为100")
    private Double deviceStressScore;

    /**
     * 设备疲劳评分（0-100）
     */
    @DecimalMin(value = "0.0", message = "设备疲劳评分最小值为0")
    @DecimalMax(value = "100.0", message = "设备疲劳评分最大值为100")
    private Double deviceFatigueScore;

    /**
     * 设备恢复评分（0-100）
     */
    @DecimalMin(value = "0.0", message = "设备恢复评分最小值为0")
    @DecimalMax(value = "100.0", message = "设备恢复评分最大值为100")
    private Double deviceRecoveryScore;

    // ===== 活动数据输入字段 =====

    /**
     * 步数（该采集周期内）
     * 范围：0-99999
     */
    @Min(value = 0, message = "步数不能为负数")
    @Max(value = 99999, message = "步数超出合理范围")
    private Integer stepCount;

    /**
     * 卡路里消耗（kcal）
     */
    @DecimalMin(value = "0.0", message = "卡路里消耗不能为负数")
    private Double calorieBurn;

    /**
     * 采集时间（设备本地时间）
     * 必填，用于时辰归属判断和数据隔离规则校验
     */
    @NotNull(message = "采集时间不能为空")
    @PastOrPresent(message = "采集时间不能晚于当前时间")
    private LocalDateTime measureTime;

    /** 活动场景（枚举字符串，对应ActivitySceneEnum，可选）*/
    private String activityScene;
}
