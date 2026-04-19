package com.yinian.ziwushichen.service.impl;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.entity.MeridianRuleConfig;
import com.yinian.ziwushichen.domain.vo.SlotRuleConfigVO;
import com.yinian.ziwushichen.mapper.MeridianRuleConfigMapper;
import com.yinian.ziwushichen.service.MeridianRuleConfigLoadService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 时辰规则配置加载服务实现
 * 启动时从数据库加载所有启用配置到内存（EnumMap），运行时直接读取缓存
 * 数据库中按时辰存储：一行对应一个时辰的权重+阈值配置
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeridianRuleConfigLoadServiceImpl implements MeridianRuleConfigLoadService {

    private final MeridianRuleConfigMapper ruleConfigMapper;

    /**
     * 时辰配置内存缓存
     * key = 时辰枚举，value = 该时辰的规则配置
     */
    private final Map<MeridianTimeSlotEnum, SlotRuleConfigVO> cache = new ConcurrentHashMap<>();

    /** 应用启动时自动加载配置 */
    @PostConstruct
    public void init() {
        refreshCache();
    }

    @Override
    public SlotRuleConfigVO getSlotConfig(MeridianTimeSlotEnum slot) {
        return cache.getOrDefault(slot, SlotRuleConfigVO.defaultConfig(slot));
    }

    @Override
    public void refreshCache() {
        log.info("开始刷新时辰规则配置缓存...");
        Map<MeridianTimeSlotEnum, SlotRuleConfigVO> newCache = new EnumMap<>(MeridianTimeSlotEnum.class);
        try {
            for (MeridianTimeSlotEnum slot : MeridianTimeSlotEnum.values()) {
                List<MeridianRuleConfig> configs = ruleConfigMapper.selectBySlot(slot.name());
                if (configs.isEmpty()) {
                    // 数据库无此时辰配置，使用默认值
                    newCache.put(slot, SlotRuleConfigVO.defaultConfig(slot));
                    continue;
                }
                // 取第一条（按 config_key="WEIGHTS_THRESHOLDS" 规范，每时辰只有一条主配置）
                MeridianRuleConfig cfg = configs.get(0);
                newCache.put(slot, toVO(slot, cfg));
            }
            cache.clear();
            cache.putAll(newCache);
            log.info("时辰规则配置缓存刷新完成，共加载 {} 个时辰配置", newCache.size());
        } catch (Exception e) {
            log.error("时辰规则配置加载失败，将继续使用默认配置", e);
        }
    }

    /**
     * 将数据库实体映射为配置视图对象，缺失字段使用默认值
     */
    private SlotRuleConfigVO toVO(MeridianTimeSlotEnum slot, MeridianRuleConfig cfg) {
        SlotRuleConfigVO def = SlotRuleConfigVO.defaultConfig(slot);
        return SlotRuleConfigVO.builder()
                .meridianTimeSlot(slot)
                .weightLoad(      nonNull(cfg.getWeightLoad(),     def.getWeightLoad()))
                .weightRecovery(  nonNull(cfg.getWeightRecovery(), def.getWeightRecovery()))
                .weightOxygen(    nonNull(cfg.getWeightOxygen(),   def.getWeightOxygen()))
                .weightRhythm(    nonNull(cfg.getWeightRhythm(),   def.getWeightRhythm()))
                .weightBaseline(  nonNull(cfg.getWeightBaseline(), def.getWeightBaseline()))
                .hrAlertHighThreshold(nonNull(cfg.getHrAlertHighThreshold(), def.getHrAlertHighThreshold()))
                .hrAlertLowThreshold( nonNull(cfg.getHrAlertLowThreshold(),  def.getHrAlertLowThreshold()))
                .spo2AlertThreshold(  nonNull(cfg.getSpo2AlertThreshold(),   def.getSpo2AlertThreshold()))
                .build();
    }

    @Override
    public Map<MeridianTimeSlotEnum, SlotRuleConfigVO> getAllSlotConfigs() {
        Map<MeridianTimeSlotEnum, SlotRuleConfigVO> result = new EnumMap<>(MeridianTimeSlotEnum.class);
        for (MeridianTimeSlotEnum slot : MeridianTimeSlotEnum.values()) {
            result.put(slot, getSlotConfig(slot));
        }
        return result;
    }

    private double nonNull(Double val, double def) { return val != null ? val : def; }
    private double nonNull(Double val, double def2, boolean dummy) { return val != null ? val : def2; }
    private int    nonNull(Integer val, int def)   { return val != null ? val : def; }
}
