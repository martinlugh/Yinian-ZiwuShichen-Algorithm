package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.MeridianWindowSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 时辰窗口快照 Mapper
 */
@Mapper
public interface MeridianWindowSnapshotMapper extends BaseMapper<MeridianWindowSnapshot> {

    /**
     * 查询指定用户某日期某时辰的快照（唯一记录）
     *
     * @param userId           用户ID
     * @param snapshotDate     快照日期
     * @param meridianTimeSlot 时辰枚举名称
     * @return 快照记录，不存在则返回 null
     */
    @Select("SELECT * FROM meridian_window_snapshot " +
            "WHERE user_id = #{userId} AND snapshot_date = #{snapshotDate} " +
            "AND meridian_time_slot = #{meridianTimeSlot} AND deleted = 0 LIMIT 1")
    MeridianWindowSnapshot selectByUserDateSlot(@Param("userId") Long userId,
                                                @Param("snapshotDate") LocalDate snapshotDate,
                                                @Param("meridianTimeSlot") String meridianTimeSlot);

    /**
     * 查询指定用户、指定时辰、指定日期范围内的所有快照
     * 用于基线候选数据收集
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param startDate        起始日期（含）
     * @param endDate          截止日期（含）
     * @return 快照列表（按 snapshot_date 降序）
     */
    @Select("SELECT * FROM meridian_window_snapshot " +
            "WHERE user_id = #{userId} AND meridian_time_slot = #{meridianTimeSlot} " +
            "AND snapshot_date BETWEEN #{startDate} AND #{endDate} " +
            "AND snapshot_status = 1 AND deleted = 0 " +
            "ORDER BY snapshot_date DESC")
    List<MeridianWindowSnapshot> selectByUserSlotDateRange(@Param("userId") Long userId,
                                                           @Param("meridianTimeSlot") String meridianTimeSlot,
                                                           @Param("startDate") LocalDate startDate,
                                                           @Param("endDate") LocalDate endDate);
}
