package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.DeviceVitalRaw;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备生命体征原始数据 Mapper
 * 所有查询均强制携带 meridian_time_slot 条件，确保时辰数据隔离
 */
@Mapper
public interface DeviceVitalRawMapper extends BaseMapper<DeviceVitalRaw> {

    /**
     * 查询指定用户、指定时辰、指定时间窗口内的有效数据
     * 严格限定在单一时辰内，禁止跨时辰扫描
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param windowStart      窗口起始时间（已裁剪至时辰内）
     * @param windowEnd        窗口结束时间
     * @return 有效数据列表（按 measure_time 升序）
     */
    List<DeviceVitalRaw> selectByUserSlotWindow(@Param("userId") Long userId,
                                                @Param("meridianTimeSlot") String meridianTimeSlot,
                                                @Param("windowStart") LocalDateTime windowStart,
                                                @Param("windowEnd") LocalDateTime windowEnd);

    /**
     * 统计指定时辰窗口内的有效数据点数量
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param windowStart      窗口起始时间
     * @param windowEnd        窗口结束时间
     * @return 有效数据点数量
     */
    int countByUserSlotWindow(@Param("userId") Long userId,
                              @Param("meridianTimeSlot") String meridianTimeSlot,
                              @Param("windowStart") LocalDateTime windowStart,
                              @Param("windowEnd") LocalDateTime windowEnd);
}
