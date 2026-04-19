package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.BaselineTypeEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.entity.BaselineCandidateSegment;
import com.yinian.ziwushichen.domain.entity.MeridianWindowSnapshot;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 基线构建服务上下文
 * 封装基线构建所需的候选数据、元信息和构建目标类型
 * 由 MeridianBaselineBuildService 内部组装，不对外暴露
 */
@Data
@Builder
public class BaselineBuildContext {

    /** 目标用户ID */
    private Long userId;

    /** 目标时辰 */
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 构建触发日期（通常为今日）*/
    private LocalDate buildDate;

    /** 目标基线类型（由候选质量决策层确定）*/
    private BaselineTypeEnum targetBaselineType;

    /**
     * 通过过滤的候选片段列表（已按 overallCandidateScore 降序排列）
     * 每个片段对应一个时辰的 snapshot + 过滤结果
     */
    private List<BaselineCandidateSegment> eligibleSegments;

    /**
     * 各候选片段对应的快照数据（与 eligibleSegments 下标对应）
     * 用于计算均值/标准差
     */
    private List<MeridianWindowSnapshot> segmentSnapshots;

    /**
     * 各候选片段对应的基线过滤结果（与 eligibleSegments 下标对应）
     * 提供各片段的权重信息
     */
    private List<BaselineFilterResult> filterResults;

    /** 参与计算的候选天数 */
    private int candidateDayCount;

    /** 数据起始日期 */
    private LocalDate dataStartDate;

    /** 数据截止日期 */
    private LocalDate dataEndDate;
}
