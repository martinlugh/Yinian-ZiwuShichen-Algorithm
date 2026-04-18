package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.MeridianTimeslotSummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 时辰健康汇总 Mapper
 */
@Mapper
public interface MeridianTimeslotSummaryMapper extends BaseMapper<MeridianTimeslotSummary> {

    /**
     * 查询指定用户某日期某时辰的汇总记录
     *
     * @param userId           用户ID
     * @param summaryDate      汇总日期
     * @param meridianTimeSlot 时辰枚举名称
     * @return 汇总记录，不存在则返回 null
     */
    @Select("SELECT * FROM meridian_timeslot_summary " +
            "WHERE user_id = #{userId} AND summary_date = #{summaryDate} " +
            "AND meridian_time_slot = #{meridianTimeSlot} AND deleted = 0 LIMIT 1")
    MeridianTimeslotSummary selectByUserDateSlot(@Param("userId") Long userId,
                                                 @Param("summaryDate") LocalDate summaryDate,
                                                 @Param("meridianTimeSlot") String meridianTimeSlot);

    /**
     * 查询指定用户某日期所有时辰的汇总（用于日报生成）
     *
     * @param userId      用户ID
     * @param summaryDate 汇总日期
     * @return 当日各时辰汇总列表
     */
    @Select("SELECT * FROM meridian_timeslot_summary " +
            "WHERE user_id = #{userId} AND summary_date = #{summaryDate} AND deleted = 0 " +
            "ORDER BY FIELD(meridian_time_slot,'ZI','CHOU','YIN','MAO','CHEN','SI','WU','WEI','SHEN','YOU','XU','HAI')")
    List<MeridianTimeslotSummary> selectByUserDate(@Param("userId") Long userId,
                                                   @Param("summaryDate") LocalDate summaryDate);
}
