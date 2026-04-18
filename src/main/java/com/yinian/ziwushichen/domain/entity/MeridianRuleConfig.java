package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 时辰评估规则配置实体
 * 存储各时辰的评分权重、阈值等可配置参数，支持运营侧动态调整无需发版
 */
@Data
@TableName("meridian_rule_config")
public class MeridianRuleConfig {

    /** 规则配置ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属时辰（NULL表示通用配置）*/
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 规则配置键（唯一标识）*/
    private String configKey;

    /** 规则配置值（JSON格式，支持复杂结构）*/
    private String configValue;

    /** 配置描述 */
    private String description;

    // ===== 各子评分权重（该时辰生效，0-1，各项之和=1）=====
    /** 负荷评分权重 */
    private Double weightLoad;
    /** 恢复健康评分权重 */
    private Double weightRecovery;
    /** 血氧评分权重 */
    private Double weightOxygen;
    /** 节律匹配评分权重 */
    private Double weightRhythm;
    /** 基线偏差评分权重 */
    private Double weightBaseline;

    // ===== 该时辰特殊阈值 =====
    /** 心率过高预警阈值（bpm）*/
    private Integer hrAlertHighThreshold;
    /** 心率过低预警阈值（bpm）*/
    private Integer hrAlertLowThreshold;
    /** 血氧预警阈值（%）*/
    private Double spo2AlertThreshold;

    /** 配置版本号（更新时递增）*/
    private Integer version;

    /** 状态：1=启用，0=禁用 */
    private Integer status;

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
