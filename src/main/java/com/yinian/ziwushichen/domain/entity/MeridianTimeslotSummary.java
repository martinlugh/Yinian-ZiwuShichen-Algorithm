package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 时辰健康汇总实体
 * 时辰结束后对该时辰所有实时评估结果进行汇总，生成最终时辰健康报告
 * 一个用户每天每个时辰最多一条汇总记录
 */
@Data
@TableName("meridian_timeslot_summary")
public class MeridianTimeslotSummary {

    /** 汇总记录ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 汇总所属日期 */
    private LocalDate summaryDate;

    /** 所属时辰 */
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 本时辰参与汇总的实时评估次数 */
    private Integer evalCount;

    // ===== 汇总评分（取各次实时评估的加权均值）=====
    /** 时辰综合评分均值 */
    private Double avgOverallScore;
    /** 时辰负荷评分均值 */
    private Double avgLoadScore;
    /** 时辰恢复健康评分均值 */
    private Double avgRecoveryHealthScore;
    /** 时辰血氧评分均值 */
    private Double avgOxygenScore;
    /** 时辰节律匹配评分均值 */
    private Double avgRhythmMatchScore;
    /** 时辰基线偏差评分均值 */
    private Double avgBaselineDeviationScore;
    /** 时辰置信度评分均值 */
    private Double avgConfidenceScore;

    /** 时辰最终健康色彩状态（由综合评分均值决定）*/
    @TableField("final_health_color_status")
    private HealthColorStatusEnum finalHealthColorStatus;

    /** 时辰最终综合评分（可与均值不同，加入时序权重修正）*/
    private Double finalOverallScore;

    /** 时辰汇总健康摘要（中西医结合）*/
    private String timeslotHealthSummary;

    /** 时辰核心行动建议 */
    private String timeslotActionAdvice;

    /** 汇总生成状态：0=待生成，1=已完成，2=数据不足 */
    private Integer summaryStatus;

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
