package com.yinian.ziwushichen.controller;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.common.response.ApiResponse;
import com.yinian.ziwushichen.domain.entity.MeridianTimeslotSummary;
import com.yinian.ziwushichen.mapper.MeridianTimeslotSummaryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 时辰健康汇总查询接口
 *
 * 路径（context-path = /api）：
 *   GET /api/meridian/summary/timeslot → 查询指定日期指定时辰的汇总
 *   GET /api/meridian/summary/daily    → 查询指定日期全时辰汇总列表
 */
@Slf4j
@RestController
@RequestMapping("/meridian/summary")
@RequiredArgsConstructor
public class MeridianSummaryController {

    private final MeridianTimeslotSummaryMapper timeslotSummaryMapper;

    /**
     * 查询指定用户在指定日期、指定时辰的健康汇总
     *
     * @param userId 用户ID
     * @param date   汇总日期（格式：yyyy-MM-dd）
     * @param slot   时辰枚举名称（如 CHEN、SI）
     * @return 时辰健康汇总记录，不存在则 data=null
     */
    @GetMapping("/timeslot")
    public ApiResponse<MeridianTimeslotSummary> getTimeslotSummary(
            @RequestParam Long userId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date,
            @RequestParam String slot) {
        MeridianTimeSlotEnum slotEnum;
        try {
            slotEnum = MeridianTimeSlotEnum.valueOf(slot.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ApiResponse.fail(400, "时辰枚举值不合法：" + slot
                    + "，有效值：ZI/CHOU/YIN/MAO/CHEN/SI/WU/WEI/SHEN/YOU/XU/HAI");
        }

        MeridianTimeslotSummary summary = timeslotSummaryMapper.selectByUserDateSlot(
                userId, date, slotEnum.name());

        if (summary == null) {
            return ApiResponse.fail(ApiResponse.ResponseCode.NOT_FOUND.getCode(),
                    date + " " + slotEnum.getDisplayName() + "时辰汇总尚未生成");
        }
        return ApiResponse.success(summary, "查询成功");
    }

    /**
     * 查询指定用户在指定日期的全部时辰健康汇总列表
     * 结果按时辰顺序排序（子→丑→寅→...→亥）
     *
     * @param userId 用户ID
     * @param date   汇总日期（格式：yyyy-MM-dd）
     * @return 当日各时辰汇总列表（可能为空列表，表示当日无数据）
     */
    @GetMapping("/daily")
    public ApiResponse<List<MeridianTimeslotSummary>> getDailySummary(
            @RequestParam Long userId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        List<MeridianTimeslotSummary> summaries = timeslotSummaryMapper.selectByUserDate(userId, date);
        String msg = summaries.isEmpty()
                ? date + " 暂无时辰汇总数据"
                : date + " 共 " + summaries.size() + " 个时辰汇总";
        return ApiResponse.success(summaries, msg);
    }
}
