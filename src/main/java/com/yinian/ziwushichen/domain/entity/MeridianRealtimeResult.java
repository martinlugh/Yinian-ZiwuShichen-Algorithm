package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.ConfidenceLevelEnum;
import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 时辰实时评估结果实体
 * 存储每次实时评估计算产生的完整输出，包括所有评分维度和文本摘要
 * 一次设备数据上报对应一条实时结果，高频写入，需关注写入性能
 */
@Data
@TableName("meridian_realtime_result")
public class MeridianRealtimeResult {

    /** 评估结果ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 本次评估的设备原始数据ID（device_vital_raw）*/
    private Long vitalRawId;

    /** 本次评估关联的活动数据ID（device_activity_raw，可为空）*/
    private Long activityRawId;

    /** 所属时辰 */
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 评估触发时间（设备采集时间）*/
    private LocalDateTime measureTime;

    // ===== 核心评分输出 =====
    /** 综合健康评分（0-100）*/
    private Double overallScore;

    /** 负荷评分（0-100，反映当前时辰身体负荷水平）*/
    private Double loadScore;

    /** 恢复健康评分（0-100，反映恢复能力）*/
    private Double recoveryHealthScore;

    /** 血氧评分（0-100）*/
    private Double oxygenScore;

    /** 节律匹配评分（0-100，反映生理节律与时辰的匹配程度）*/
    private Double rhythmMatchScore;

    /** 基线偏差评分（0-100，100=无偏差，分值越低偏差越大）*/
    private Double baselineDeviationScore;

    /** 置信度评分（0-100）*/
    private Double confidenceScore;

    /** 置信度等级 */
    @TableField("confidence_level")
    private ConfidenceLevelEnum confidenceLevel;

    // ===== 健康色彩状态 =====
    /** 健康色彩状态（非医疗诊断，仅健康提示）*/
    @TableField("health_color_status")
    private HealthColorStatusEnum healthColorStatus;

    // ===== 文本输出 =====
    /**
     * 主要驱动因素（JSON数组格式）
     * 示例：["心率偏高","血氧轻度下降","HRV明显降低"]
     */
    private String mainDrivers;

    /** 颜色变化原因（当与上一次评估颜色不同时填写）*/
    private String colorChangeReason;

    /** 西医摘要（描述当前生理状态，非诊断）*/
    private String medicalSummary;

    /** 中医时辰摘要（结合当令经络的健康解读）*/
    private String tcmMeridianSummary;

    /** 行动建议（具体可执行的健康行为建议）*/
    private String actionAdvice;

    // ===== 基线使用情况 =====
    /** 本次评估使用的基线ID */
    private Long usedBaselineId;

    /** 本次评估使用的基线类型 */
    private String usedBaselineType;

    /** 是否删除：0=未删除，1=已删除 */
    @TableLogic
    private Integer deleted;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
