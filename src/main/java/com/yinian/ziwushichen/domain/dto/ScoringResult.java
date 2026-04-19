package com.yinian.ziwushichen.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 评分服务输出
 * 包含 7 个维度评分及驱动因素标签，供颜色决策和文本生成服务消费
 */
@Data
@Builder
public class ScoringResult {

    /** 综合健康评分（0-100，各维度加权汇总）*/
    private double overallScore;

    /** 负荷评分（0-100，100=身体负担最轻）*/
    private double loadScore;

    /** 恢复健康评分（0-100，反映副交感张力与疲劳恢复状况）*/
    private double recoveryHealthScore;

    /** 血氧评分（0-100，血氧越高越好）*/
    private double oxygenScore;

    /** 节律匹配评分（0-100，当前生理节律与时辰期望的吻合程度）*/
    private double rhythmMatchScore;

    /** 基线偏差评分（0-100，100=完全吻合基线，越低偏离越大）*/
    private double baselineDeviationScore;

    /** 置信度评分（0-100，受基线类型、数据完整度、窗口大小影响）*/
    private double confidenceScore;

    /**
     * 主要驱动因素标签（中文短语，如"心率偏高"、"血氧轻度下降"）
     * 按重要程度降序排列，最多取前 5 个向前端展示
     */
    private List<String> mainDrivers;

    /**
     * 严重异常标记列表（用于颜色决策服务判断是否直接触发红色预警）
     * 示例："血氧危急（SPO2<90%）"、"心率极值（>200bpm）"
     */
    private List<String> criticalAbnormalities;
}
