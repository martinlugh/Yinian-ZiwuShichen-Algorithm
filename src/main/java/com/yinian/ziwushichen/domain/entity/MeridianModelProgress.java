package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 时辰模型成熟度进度实体
 * 追踪每个用户每个时辰的个人化模型建立进度
 * 用于前端展示"个性化程度"和基线降级决策依据
 */
@Data
@TableName("meridian_model_progress")
public class MeridianModelProgress {

    /** 进度记录ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 所属时辰 */
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 已积累的合格候选天数（分母为基线要求最少天数）*/
    private Integer accumulatedEligibleDays;

    /** 已积累的优质候选天数 */
    private Integer accumulatedHighQualityDays;

    /** 个人健康基线是否已建立：0=否，1=是 */
    private Integer personalHealthyBaselineReady;

    /** 个人稳定基线是否已建立：0=否，1=是 */
    private Integer personalStableBaselineReady;

    /** 当前生效的基线类型 */
    private String currentBaselineType;

    /** 当前生效基线ID */
    private Long currentBaselineId;

    /** 最近一次基线更新日期 */
    private LocalDate lastBaselineUpdateDate;

    /** 连续稳定达标天数（用于判断个人稳定基线建立条件）*/
    private Integer consecutiveStableDays;

    /** 模型成熟度百分比（0-100，100=完全个性化）*/
    private Double modelMaturityPercent;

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
