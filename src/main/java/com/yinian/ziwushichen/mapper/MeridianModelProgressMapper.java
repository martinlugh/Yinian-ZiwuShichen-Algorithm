package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.MeridianModelProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 时辰模型成熟度进度 Mapper
 */
@Mapper
public interface MeridianModelProgressMapper extends BaseMapper<MeridianModelProgress> {

    /**
     * 查询指定用户、指定时辰的进度记录
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @return 进度记录，不存在则返回 null（首次访问需先创建）
     */
    @Select("SELECT * FROM meridian_model_progress " +
            "WHERE user_id = #{userId} AND meridian_time_slot = #{meridianTimeSlot} AND deleted = 0 LIMIT 1")
    MeridianModelProgress selectByUserAndSlot(@Param("userId") Long userId,
                                              @Param("meridianTimeSlot") String meridianTimeSlot);

    /**
     * 查询指定用户所有时辰的进度记录（用于全局成熟度展示）
     *
     * @param userId 用户ID
     * @return 所有时辰进度列表
     */
    @Select("SELECT * FROM meridian_model_progress " +
            "WHERE user_id = #{userId} AND deleted = 0 " +
            "ORDER BY FIELD(meridian_time_slot,'ZI','CHOU','YIN','MAO','CHEN','SI','WU','WEI','SHEN','YOU','XU','HAI')")
    List<MeridianModelProgress> selectAllByUser(@Param("userId") Long userId);
}
