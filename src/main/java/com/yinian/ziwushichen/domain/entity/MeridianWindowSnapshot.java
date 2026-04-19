package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 时辰窗口快照实体
 * 每个时辰结束后聚合该时辰内所有原始数据，生成统计快照
 * 快照为不可变记录，一旦生成不得修改（时辰已过，数据已固定）
 */
@Data
@TableName("meridian_window_snapshot")
public class MeridianWindowSnapshot {

    /** 快照ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 快照所属日期 */
    private LocalDate snapshotDate;

    /** 所属时辰 */
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 时辰开始时间 */
    private LocalDateTime slotStartTime;

    /** 时辰结束时间 */
    private LocalDateTime slotEndTime;

    /** 有效心率数据点数量 */
    private Integer validHeartRateCount;

    /** 平均心率（bpm）*/
    private Double avgHeartRate;

    /** 最大心率（bpm）*/
    private Double maxHeartRate;

    /** 最小心率（bpm）*/
    private Double minHeartRate;

    /** 平均血氧（%）*/
    private Double avgSpo2;

    /** 最低血氧（%）*/
    private Double minSpo2;

    /** HRV-RMSSD（RR间期均方根，毫秒）*/
    private Double hrvRmssd;

    /** HRV-SDNN（RR间期标准差，毫秒）*/
    private Double hrvSdnn;

    /** 平均设备压力评分 */
    private Double avgDeviceStressScore;

    /** 平均设备疲劳评分 */
    private Double avgDeviceFatigueScore;

    /** 平均设备恢复评分 */
    private Double avgDeviceRecoveryScore;

    /** 该时辰累计步数 */
    private Integer totalStepCount;

    /** 该时辰累计卡路里消耗（kcal）*/
    private Double totalCalorieBurn;

    /** 主要情绪状态（出现频次最高）*/
    private String dominantEmotionState;

    /** 数据完整度（0-1，有效数据占时辰总时长的比例）*/
    private Double dataCompleteness;

    /** 快照生成状态：0=生成中，1=已完成，2=数据不足跳过 */
    private Integer snapshotStatus;

    /** 备注（如数据不足原因等）*/
    private String remark;

    /** 是否删除：0=未删除，1=已删除 */
    @TableLogic
    private Integer deleted;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
