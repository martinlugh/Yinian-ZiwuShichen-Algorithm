package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.ActivitySceneEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

/**
 * 基线健康过滤服务输入参数
 * 从 MeridianWindowSnapshot 映射而来，包含时辰聚合统计数据
 * 用于 BaselineHealthFilterService 判断该时辰片段是否适合纳入基线
 */
@Data
@Builder
public class BaselineFilterInput {

    /** 关联用户ID */
    private Long userId;

    /** 快照所属日期 */
    private LocalDate segmentDate;

    /** 所属时辰 */
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 关联快照ID（用于回溯）*/
    private Long snapshotId;

    // ===== 心率统计 =====
    /** 时辰内平均心率（bpm）*/
    private Double avgHeartRate;
    /** 时辰内最高心率（bpm）*/
    private Double maxHeartRate;
    /** 时辰内最低心率（bpm）*/
    private Double minHeartRate;
    /** 有效心率数据点数量 */
    private Integer validHeartRateCount;

    // ===== 血氧统计 =====
    /** 时辰内平均血氧（%）*/
    private Double avgSpo2;
    /** 时辰内最低血氧（%）*/
    private Double minSpo2;

    // ===== HRV统计 =====
    /** HRV-RMSSD（毫秒）*/
    private Double hrvRmssd;
    /** HRV-SDNN（毫秒）*/
    private Double hrvSdnn;

    // ===== 设备评分 =====
    /** 平均设备压力评分 */
    private Double avgDeviceStressScore;
    /** 平均设备疲劳评分 */
    private Double avgDeviceFatigueScore;
    /** 平均设备恢复评分 */
    private Double avgDeviceRecoveryScore;

    // ===== 活动数据 =====
    /** 时辰内累计步数 */
    private Integer totalStepCount;
    /** 时辰内累计卡路里消耗（kcal）*/
    private Double totalCalorieBurn;
    /** 主要活动场景（由 ActivitySceneService 识别）*/
    private ActivitySceneEnum dominantActivityScene;

    // ===== 数据质量 =====
    /** 数据完整度（0-1，有效数据占时辰时长比例）*/
    private Double dataCompleteness;
}
