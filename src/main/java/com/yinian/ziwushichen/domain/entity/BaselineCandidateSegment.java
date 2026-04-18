package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.BaselineEligibilityLevelEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 基线候选片段实体
 * 记录每日每时辰的数据质量评估结果，合格的片段将参与个人基线计算
 * 与meridian_window_snapshot为1:1关系（一个快照对应一个候选评估）
 */
@Data
@TableName("baseline_candidate_segment")
public class BaselineCandidateSegment {

    /** 记录ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 关联时辰窗口快照ID */
    private Long snapshotId;

    /** 所属日期 */
    private LocalDate segmentDate;

    /** 所属时辰 */
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 基线候选合格等级 */
    @TableField("eligibility_level")
    private BaselineEligibilityLevelEnum eligibilityLevel;

    /** 是否已被纳入基线计算：0=未纳入，1=已纳入 */
    private Integer usedInBaseline;

    /** 数据完整度得分（0-100）*/
    private Double completenessScore;

    /** 数据稳定性得分（0-100，基于HRV等波动指标）*/
    private Double stabilityScore;

    /** 场景适宜性得分（0-100，静息/睡眠得分高）*/
    private Double sceneScore;

    /** 综合候选质量得分（0-100）*/
    private Double overallCandidateScore;

    /** 不合格原因（INELIGIBLE时填写）*/
    private String ineligibleReason;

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
