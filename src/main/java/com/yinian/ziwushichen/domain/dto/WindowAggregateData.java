package com.yinian.ziwushichen.domain.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 评估时间窗口聚合数据
 * 将窗口内所有原始数据点（DeviceVitalRaw + DeviceActivityRaw）聚合为单一统计快照
 * 供评分服务使用，不依赖数据库原始记录格式
 */
@Data
@Builder
public class WindowAggregateData {

    // ===== 数据元信息 =====
    /** 窗口内有效心率数据点数量 */
    private int validDataPointCount;
    /** 数据完整度（0-1，有效点数 / 理论最大点数）*/
    private double dataCompleteness;

    // ===== 心率统计 =====
    /** 窗口内平均心率（bpm）*/
    private Double avgHeartRate;
    /** 窗口内最高心率（bpm）*/
    private Double maxHeartRate;
    /** 窗口内最低心率（bpm）*/
    private Double minHeartRate;

    // ===== 血氧统计 =====
    /** 窗口内平均血氧（%）*/
    private Double avgSpo2;
    /** 窗口内最低血氧（%）*/
    private Double minSpo2;

    // ===== HRV 统计（基于窗口内所有RR间期合并计算）=====
    /** 合并计算的 RMSSD（毫秒），-1.0 表示数据不足 */
    private Double avgRmssd;
    /** 合并计算的 SDNN（毫秒），-1.0 表示数据不足 */
    private Double avgSdnn;

    // ===== 设备评分统计 =====
    /** 窗口内设备压力评分均值 */
    private Double avgDeviceStressScore;
    /** 窗口内设备疲劳评分均值 */
    private Double avgDeviceFatigueScore;
    /** 窗口内设备恢复评分均值 */
    private Double avgDeviceRecoveryScore;

    // ===== 活动统计 =====
    /** 窗口内累计步数 */
    private Integer totalStepCount;
    /** 窗口内累计卡路里消耗（kcal）*/
    private Double totalCalorieBurn;
}
