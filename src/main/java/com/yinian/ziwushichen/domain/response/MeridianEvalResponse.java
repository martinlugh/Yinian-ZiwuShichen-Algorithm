package com.yinian.ziwushichen.domain.response;

import com.yinian.ziwushichen.common.enums.ConfidenceLevelEnum;
import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 时辰健康评估接口响应体
 * 包含本次评估的所有输出字段，供APP端直接渲染
 */
@Data
public class MeridianEvalResponse {

    /** 本次评估结果ID（用于客户端追踪和反馈）*/
    private Long resultId;

    /** 用户ID */
    private Long userId;

    /** 所属时辰 */
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 时辰中文名称（冗余，减少客户端枚举解析）*/
    private String meridianTimeSlotName;

    /** 当令经络名称 */
    private String meridianName;

    /** 评估触发时间 */
    private LocalDateTime measureTime;

    // ===== 核心评分输出 =====
    /** 综合健康评分（0-100）*/
    private Double overallScore;

    /** 负荷评分（0-100）*/
    private Double loadScore;

    /** 恢复健康评分（0-100）*/
    private Double recoveryHealthScore;

    /** 血氧评分（0-100）*/
    private Double oxygenScore;

    /** 节律匹配评分（0-100）*/
    private Double rhythmMatchScore;

    /** 基线偏差评分（0-100，100=无偏差）*/
    private Double baselineDeviationScore;

    /** 置信度评分（0-100）*/
    private Double confidenceScore;

    /** 置信度等级 */
    private ConfidenceLevelEnum confidenceLevel;

    /** 置信度等级中文名称 */
    private String confidenceLevelName;

    // ===== 健康色彩状态 =====
    /** 健康色彩状态枚举（非诊断，仅提示）*/
    private HealthColorStatusEnum healthColorStatus;

    /** 健康色彩颜色代码（供前端渲染）*/
    private String healthColorCode;

    /** 健康色彩中文名称 */
    private String healthColorName;

    // ===== 文本输出 =====
    /** 主要驱动因素列表 */
    private List<String> mainDrivers;

    /** 颜色变化原因（与上次不同时才有值）*/
    private String colorChangeReason;

    /** 西医生理状态摘要（非诊断）*/
    private String medicalSummary;

    /** 中医时辰养生摘要 */
    private String tcmMeridianSummary;

    /** 行动建议（具体可执行）*/
    private String actionAdvice;

    // ===== 基线使用情况（透明度设计）=====
    /** 本次使用的基线类型名称 */
    private String usedBaselineTypeName;

    /** 模型成熟度百分比（提示个性化程度）*/
    private Double modelMaturityPercent;
}
