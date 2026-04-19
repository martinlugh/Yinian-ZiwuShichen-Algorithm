package com.yinian.ziwushichen.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yinian.ziwushichen.common.enums.BaselineTypeEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.common.response.ApiResponse;
import com.yinian.ziwushichen.domain.entity.MeridianRealtimeResult;
import com.yinian.ziwushichen.domain.vo.MeridianEvalVO;
import com.yinian.ziwushichen.engine.MeridianTimeEngine;
import com.yinian.ziwushichen.mapper.MeridianRealtimeResultMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 时辰实时评估查询接口
 *
 * 路径（context-path = /api）：
 *   GET /api/meridian/realtime/current → 查询当前时辰最新评估结果
 */
@Slf4j
@RestController
@RequestMapping("/meridian/realtime")
@RequiredArgsConstructor
public class MeridianRealtimeController {

    private final MeridianRealtimeResultMapper realtimeResultMapper;
    private final MeridianTimeEngine           timeEngine;
    private final ObjectMapper                 objectMapper;

    /**
     * 查询指定用户当前时辰的最新实时评估结果
     *
     * 当前时辰由服务器时间自动解析，返回该时辰内最近一次评估的精简卡片视图。
     * 若当前时辰尚无评估记录，返回 data=null 且 code=4001（数据不足）。
     *
     * @param userId 用户ID
     * @return 最新评估精简视图（MeridianEvalVO）
     */
    @GetMapping("/current")
    public ApiResponse<MeridianEvalVO> getCurrent(@RequestParam Long userId) {
        LocalDateTime now = LocalDateTime.now();
        MeridianTimeSlotEnum currentSlot = timeEngine.resolveTimeSlot(now);
        LocalDateTime slotStart = timeEngine.getSlotStart(now, currentSlot);

        // 查询当前时辰全量评估记录，取最新一条
        List<MeridianRealtimeResult> results = realtimeResultMapper.selectByUserSlotWindow(
                userId, currentSlot.name(), slotStart, now);

        if (results == null || results.isEmpty()) {
            return ApiResponse.fail(
                    ApiResponse.ResponseCode.DATA_INSUFFICIENT.getCode(),
                    currentSlot.getDisplayName() + "时辰尚无评估记录，请先上报数据");
        }

        MeridianRealtimeResult latest = results.get(results.size() - 1);
        return ApiResponse.success(toEvalVO(latest), "查询成功");
    }

    // ========== 内部转换 ==========

    private MeridianEvalVO toEvalVO(MeridianRealtimeResult r) {
        MeridianEvalVO vo = new MeridianEvalVO();
        vo.setResultId(r.getId());
        vo.setMeridianTimeSlot(r.getMeridianTimeSlot());
        vo.setSlotDisplayName(r.getMeridianTimeSlot().getDisplayName());
        vo.setMeridianName(r.getMeridianTimeSlot().getMeridian());
        vo.setMeasureTime(r.getMeasureTime());

        // 综合评分保留1位小数
        if (r.getOverallScore() != null) {
            vo.setOverallScore(Math.round(r.getOverallScore() * 10.0) / 10.0);
        }

        // 健康色彩信息
        if (r.getHealthColorStatus() != null) {
            vo.setHealthColorStatus(r.getHealthColorStatus());
            vo.setHealthColorCode(r.getHealthColorStatus().getColorCode());
            vo.setHealthColorLabel(r.getHealthColorStatus().getDisplayName());
        }

        // 主驱动因素（最多3个）
        List<String> drivers = parseJsonList(r.getMainDrivers());
        vo.setTopDrivers(drivers.subList(0, Math.min(3, drivers.size())));

        // 从西医摘要提取第一句话作为简短摘要
        vo.setBriefSummary(firstSentence(r.getMedicalSummary(), 80));

        // 从行动建议提取第一句话作为核心建议
        vo.setPrimaryAdvice(firstSentence(r.getActionAdvice(), 60));

        // 是否已建立个人基线
        vo.setPersonalizedBaseline(
                r.getUsedBaselineType() != null
                        && !BaselineTypeEnum.GENERAL_REFERENCE.name().equals(r.getUsedBaselineType()));

        // 置信度等级标签
        vo.setConfidenceLabel(r.getConfidenceLevel() != null
                ? r.getConfidenceLevel().getDisplayName() : "未知");

        return vo;
    }

    private List<String> parseJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.debug("主驱动因素JSON解析失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private String firstSentence(String text, int maxLen) {
        if (text == null || text.isBlank()) return "";
        int idx = text.indexOf('。');
        if (idx >= 0 && idx <= maxLen) return text.substring(0, idx + 1);
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "…";
    }
}
