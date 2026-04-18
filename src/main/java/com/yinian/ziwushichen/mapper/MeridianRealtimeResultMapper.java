package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.MeridianRealtimeResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 时辰实时评估结果 Mapper
 */
@Mapper
public interface MeridianRealtimeResultMapper extends BaseMapper<MeridianRealtimeResult> {

    /**
     * 查询指定用户、时辰、时间窗口内的实时评估结果列表
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param windowStart      窗口起始时间
     * @param windowEnd        窗口结束时间
     * @return 评估结果列表（按 measure_time 升序）
     */
    @Select("SELECT * FROM meridian_realtime_result " +
            "WHERE user_id = #{userId} AND meridian_time_slot = #{meridianTimeSlot} " +
            "AND measure_time BETWEEN #{windowStart} AND #{windowEnd} " +
            "AND deleted = 0 ORDER BY measure_time ASC")
    List<MeridianRealtimeResult> selectByUserSlotWindow(@Param("userId") Long userId,
                                                        @Param("meridianTimeSlot") String meridianTimeSlot,
                                                        @Param("windowStart") LocalDateTime windowStart,
                                                        @Param("windowEnd") LocalDateTime windowEnd);

    /**
     * 查询用户在指定时辰内的最新一条评估结果（用于颜色变化对比）
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param beforeTime       在此时间之前
     * @return 最新评估结果，无则返回 null
     */
    @Select("SELECT * FROM meridian_realtime_result " +
            "WHERE user_id = #{userId} AND meridian_time_slot = #{meridianTimeSlot} " +
            "AND measure_time < #{beforeTime} AND deleted = 0 " +
            "ORDER BY measure_time DESC LIMIT 1")
    MeridianRealtimeResult selectLatestBefore(@Param("userId") Long userId,
                                              @Param("meridianTimeSlot") String meridianTimeSlot,
                                              @Param("beforeTime") LocalDateTime beforeTime);
}
