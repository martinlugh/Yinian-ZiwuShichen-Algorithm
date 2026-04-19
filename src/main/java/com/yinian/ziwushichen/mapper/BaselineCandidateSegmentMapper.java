package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.BaselineCandidateSegment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 基线候选片段 Mapper
 */
@Mapper
public interface BaselineCandidateSegmentMapper extends BaseMapper<BaselineCandidateSegment> {

    /**
     * 查询指定用户、时辰、日期范围内的合格候选片段
     * 只返回 eligibility_level != 'INELIGIBLE' 的记录，按综合得分降序
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param startDate        起始日期（含）
     * @param endDate          截止日期（含）
     * @return 合格候选片段列表
     */
    List<BaselineCandidateSegment> selectEligibleCandidates(@Param("userId") Long userId,
                                                            @Param("meridianTimeSlot") String meridianTimeSlot,
                                                            @Param("startDate") LocalDate startDate,
                                                            @Param("endDate") LocalDate endDate);

    /**
     * 查询指定用户、时辰、日期范围内的优质候选片段（HIGH_QUALITY等级）
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param startDate        起始日期（含）
     * @param endDate          截止日期（含）
     * @return 优质候选片段列表
     */
    List<BaselineCandidateSegment> selectHighQualityCandidates(@Param("userId") Long userId,
                                                               @Param("meridianTimeSlot") String meridianTimeSlot,
                                                               @Param("startDate") LocalDate startDate,
                                                               @Param("endDate") LocalDate endDate);

    /**
     * 将已纳入基线计算的候选片段标记为已使用
     *
     * @param snapshotIds 快照ID列表
     * @return 更新行数
     */
    int markAsUsedInBaseline(@Param("snapshotIds") List<Long> snapshotIds);
}
