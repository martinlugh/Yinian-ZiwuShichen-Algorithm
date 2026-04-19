package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.DeviceActivityRaw;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备活动量原始数据 Mapper
 */
@Mapper
public interface DeviceActivityRawMapper extends BaseMapper<DeviceActivityRaw> {

    /**
     * 查询指定用户、时辰、时间窗口内的活动数据
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param windowStart      窗口起始时间
     * @param windowEnd        窗口结束时间
     * @return 活动数据列表（按 measure_time 升序）
     */
    List<DeviceActivityRaw> selectByUserSlotWindow(@Param("userId") Long userId,
                                                   @Param("meridianTimeSlot") String meridianTimeSlot,
                                                   @Param("windowStart") LocalDateTime windowStart,
                                                   @Param("windowEnd") LocalDateTime windowEnd);

    /**
     * 查询指定时辰窗口内的累计步数和卡路里总和（用于快速聚合）
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param windowStart      窗口起始时间
     * @param windowEnd        窗口结束时间
     * @return Object[0]=totalStepCount(Long), Object[1]=totalCalorieBurn(Double)，无数据返回 null
     */
    Object[] sumActivityByUserSlotWindow(@Param("userId") Long userId,
                                         @Param("meridianTimeSlot") String meridianTimeSlot,
                                         @Param("windowStart") LocalDateTime windowStart,
                                         @Param("windowEnd") LocalDateTime windowEnd);
}
