package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.vo.SlotRuleConfigVO;

import java.util.Map;

/**
 * 时辰规则配置加载服务接口
 * 读取 meridian_rule_config 表并在内存中缓存，提供类型化访问接口
 * 支持热刷新（在运营侧修改配置后无需重启）
 */
public interface MeridianRuleConfigLoadService {

    /**
     * 获取指定时辰的规则配置
     * 若数据库中无对应配置，返回默认值（见 SlotRuleConfigVO.defaultConfig）
     *
     * @param slot 目标时辰
     * @return 时辰规则配置，永不返回 null
     */
    SlotRuleConfigVO getSlotConfig(MeridianTimeSlotEnum slot);

    /**
     * 获取全部12个时辰的规则配置（用于管理接口展示）
     *
     * @return 以时辰枚举为 key 的配置映射
     */
    Map<MeridianTimeSlotEnum, SlotRuleConfigVO> getAllSlotConfigs();

    /**
     * 强制刷新内存缓存（从数据库重新加载所有配置）
     * 通常由运营后台在修改配置后调用
     */
    void refreshCache();
}
