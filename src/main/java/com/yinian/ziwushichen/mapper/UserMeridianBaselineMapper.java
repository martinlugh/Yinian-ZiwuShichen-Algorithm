package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.UserMeridianBaseline;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用户子午时辰基线 Mapper
 */
@Mapper
public interface UserMeridianBaselineMapper extends BaseMapper<UserMeridianBaseline> {

    /**
     * 查询指定用户、时辰当前生效的基线（is_current=1）
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @return 当前生效基线，不存在则返回 null
     */
    @Select("SELECT * FROM user_meridian_baseline " +
            "WHERE user_id = #{userId} AND meridian_time_slot = #{meridianTimeSlot} " +
            "AND is_current = 1 AND deleted = 0 " +
            "ORDER BY version DESC LIMIT 1")
    UserMeridianBaseline selectCurrentBaseline(@Param("userId") Long userId,
                                               @Param("meridianTimeSlot") String meridianTimeSlot);

    /**
     * 查询指定用户、时辰当前生效的最高优先级基线
     * 优先级：PERSONAL_STABLE > PERSONAL_HEALTHY > GENERAL_REFERENCE
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @return 最高优先级生效基线
     */
    UserMeridianBaseline selectBestCurrentBaseline(@Param("userId") Long userId,
                                                   @Param("meridianTimeSlot") String meridianTimeSlot);

    /**
     * 将指定用户、时辰的所有旧版本基线设为非当前（is_current=0）
     * 在写入新版本基线之前调用，确保只有一条当前生效记录
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param baselineType     基线类型（只废弃相同类型的旧版本）
     * @return 更新行数
     */
    @Update("UPDATE user_meridian_baseline SET is_current = 0 " +
            "WHERE user_id = #{userId} AND meridian_time_slot = #{meridianTimeSlot} " +
            "AND baseline_type = #{baselineType} AND deleted = 0")
    int invalidateByType(@Param("userId") Long userId,
                         @Param("meridianTimeSlot") String meridianTimeSlot,
                         @Param("baselineType") String baselineType);

    /**
     * 查询指定用户、时辰的基线版本号最大值（用于递增版本号）
     *
     * @param userId           用户ID
     * @param meridianTimeSlot 时辰枚举名称
     * @param baselineType     基线类型
     * @return 最大版本号，无记录则返回 0
     */
    @Select("SELECT COALESCE(MAX(version), 0) FROM user_meridian_baseline " +
            "WHERE user_id = #{userId} AND meridian_time_slot = #{meridianTimeSlot} " +
            "AND baseline_type = #{baselineType} AND deleted = 0")
    int selectMaxVersion(@Param("userId") Long userId,
                         @Param("meridianTimeSlot") String meridianTimeSlot,
                         @Param("baselineType") String baselineType);

    /**
     * 查询用户所有时辰的当前生效基线（用于模型成熟度概览）
     *
     * @param userId 用户ID
     * @return 各时辰当前生效基线列表
     */
    @Select("SELECT * FROM user_meridian_baseline " +
            "WHERE user_id = #{userId} AND is_current = 1 AND deleted = 0 " +
            "ORDER BY FIELD(meridian_time_slot,'ZI','CHOU','YIN','MAO','CHEN','SI','WU','WEI','SHEN','YOU','XU','HAI')")
    List<UserMeridianBaseline> selectAllCurrentByUser(@Param("userId") Long userId);
}
