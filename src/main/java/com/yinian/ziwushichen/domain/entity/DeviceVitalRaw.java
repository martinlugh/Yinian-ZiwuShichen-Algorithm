package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.EmotionStateEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备生命体征原始数据实体
 * 存储可穿戴设备上传的每次心率、血氧、RR间期、情绪等生理数据点
 * 严格按时辰隔离：写入时记录所属时辰，查询时不得跨时辰混用
 */
@Data
@TableName("device_vital_raw")
public class DeviceVitalRaw {

    /** 记录ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 设备ID */
    private String deviceId;

    /** 心率（bpm，范围20-300）*/
    private Integer heartRate;

    /** 血氧饱和度（%，范围0-100，精度0.1）*/
    private Double spo2;

    /**
     * RR间期序列（毫秒，JSON数组格式存储）
     * 示例：[820,810,835,800]
     * 最少需要5个有效值才可进行HRV计算
     */
    private String rrIntervals;

    /** 情绪状态（来自设备识别或用户自报）*/
    @TableField("emotion_state")
    private EmotionStateEnum emotionState;

    /** 设备压力评分（0-100，设备厂商算法输出）*/
    private Double deviceStressScore;

    /** 设备疲劳评分（0-100，设备厂商算法输出）*/
    private Double deviceFatigueScore;

    /** 设备恢复评分（0-100，设备厂商算法输出）*/
    private Double deviceRecoveryScore;

    /** 采集时间（设备本地时间，精确到秒）*/
    private LocalDateTime measureTime;

    /** 所属时辰（写入时根据measureTime自动确定，避免查询时重复计算）*/
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 数据质量标记：1=有效，0=存疑（信号弱/运动伪差）*/
    private Integer dataQualityFlag;

    /** 是否删除：0=未删除，1=已删除 */
    @TableLogic
    private Integer deleted;

    /** 创建时间（服务器写入时间）*/
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
