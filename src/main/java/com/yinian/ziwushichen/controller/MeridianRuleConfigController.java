package com.yinian.ziwushichen.controller;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.common.response.ApiResponse;
import com.yinian.ziwushichen.domain.vo.SlotRuleConfigVO;
import com.yinian.ziwushichen.service.MeridianRuleConfigLoadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 时辰规则配置查询接口
 *
 * 路径（context-path = /api）：
 *   GET  /api/meridian/rule-config/list    → 查询全部时辰规则配置（从内存缓存读取）
 *   POST /api/meridian/rule-config/refresh → 强制刷新配置缓存（从数据库重新加载）
 */
@Slf4j
@RestController
@RequestMapping("/meridian/rule-config")
@RequiredArgsConstructor
public class MeridianRuleConfigController {

    private final MeridianRuleConfigLoadService ruleConfigLoadService;

    /**
     * 查询全部12个时辰的评估规则配置
     *
     * 直接从内存缓存读取，不访问数据库，响应极快。
     * 若某时辰在 meridian_rule_config 表中无配置，则返回该时辰的默认配置值。
     *
     * @return 以时辰枚举名称为 key 的配置映射（12个时辰均有值）
     */
    @GetMapping("/list")
    public ApiResponse<Map<MeridianTimeSlotEnum, SlotRuleConfigVO>> listRuleConfigs() {
        Map<MeridianTimeSlotEnum, SlotRuleConfigVO> allConfigs = ruleConfigLoadService.getAllSlotConfigs();
        return ApiResponse.success(allConfigs, "共返回 " + allConfigs.size() + " 个时辰规则配置");
    }

    /**
     * 强制刷新时辰规则配置缓存
     *
     * 在 meridian_rule_config 表中修改配置后，调用此接口使修改立即生效（无需重启服务）。
     * 刷新期间短暂使用旧缓存，完成后原子替换，不影响在途请求。
     *
     * @return 刷新结果
     */
    @PostMapping("/refresh")
    public ApiResponse<Void> refreshCache() {
        log.info("手动触发规则配置缓存刷新");
        ruleConfigLoadService.refreshCache();
        return ApiResponse.success(null, "规则配置缓存已刷新");
    }
}
