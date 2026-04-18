package com.yinian.ziwushichen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yinian.ziwushichen.domain.entity.MeridianRuleConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 时辰评估规则配置 Mapper
 */
@Mapper
public interface MeridianRuleConfigMapper extends BaseMapper<MeridianRuleConfig> {

    /**
     * 查询指定时辰的所有启用配置
     *
     * @param meridianTimeSlot 时辰枚举名称
     * @return 配置列表
     */
    @Select("SELECT * FROM meridian_rule_config " +
            "WHERE meridian_time_slot = #{meridianTimeSlot} AND status = 1 AND deleted = 0")
    List<MeridianRuleConfig> selectBySlot(@Param("meridianTimeSlot") String meridianTimeSlot);

    /**
     * 查询通用配置（meridian_time_slot 为 NULL 的配置）
     *
     * @return 通用配置列表
     */
    @Select("SELECT * FROM meridian_rule_config " +
            "WHERE meridian_time_slot IS NULL AND status = 1 AND deleted = 0")
    List<MeridianRuleConfig> selectGeneralConfigs();

    /**
     * 按时辰和配置键精确查询
     *
     * @param meridianTimeSlot 时辰枚举名称（可为 null 查通用配置）
     * @param configKey        配置键
     * @return 配置记录
     */
    @Select("<script>" +
            "SELECT * FROM meridian_rule_config WHERE config_key = #{configKey} AND status = 1 AND deleted = 0 " +
            "<if test='meridianTimeSlot != null'>AND meridian_time_slot = #{meridianTimeSlot}</if>" +
            "<if test='meridianTimeSlot == null'>AND meridian_time_slot IS NULL</if>" +
            "LIMIT 1</script>")
    MeridianRuleConfig selectBySlotAndKey(@Param("meridianTimeSlot") String meridianTimeSlot,
                                          @Param("configKey") String configKey);
}
