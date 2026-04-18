package com.yinian.ziwushichen.domain.vo;

import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 时辰健康评估视图对象
 * 用于前端卡片展示，精简字段，突出核心健康状态和关键指标
 * 适用于列表页/历史回顾等轻量展示场景
 */
@Data
public class MeridianEvalVO {

    /** 评估结果ID */
    private Long resultId;

    /** 所属时辰 */
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 时辰中文显示名 */
    private String slotDisplayName;

    /** 当令经络名 */
    private String meridianName;

    /** 采集时间 */
    private LocalDateTime measureTime;

    // ===== 卡片核心展示 =====
    /** 综合健康评分（保留1位小数）*/
    private Double overallScore;

    /** 健康色彩状态 */
    private HealthColorStatusEnum healthColorStatus;

    /** 健康色彩颜色代码 */
    private String healthColorCode;

    /** 健康色彩中文标签 */
    private String healthColorLabel;

    // ===== 关键维度摘要（用于卡片副标题）=====
    /** 主要异常因素（最多展示前3个）*/
    private List<String> topDrivers;

    /** 一句话健康小结（从medicalSummary提炼）*/
    private String briefSummary;

    /** 核心行动建议（最重要的一条）*/
    private String primaryAdvice;

    // ===== 个性化程度标签 =====
    /** 是否已建立个人基线（true=个性化，false=使用通用基线）*/
    private Boolean personalizedBaseline;

    /** 置信度等级中文标签（高/中/低）*/
    private String confidenceLabel;
}
