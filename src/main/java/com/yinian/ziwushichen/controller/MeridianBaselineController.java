package com.yinian.ziwushichen.controller;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.common.response.ApiResponse;
import com.yinian.ziwushichen.domain.entity.MeridianModelProgress;
import com.yinian.ziwushichen.domain.entity.UserMeridianBaseline;
import com.yinian.ziwushichen.mapper.MeridianModelProgressMapper;
import com.yinian.ziwushichen.service.MeridianBaselineBuildService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 时辰基线与模型成熟度接口
 *
 * 路径（context-path = /api）：
 *   POST /api/meridian/baseline/rebuild → 手动触发基线重建
 *   GET  /api/meridian/model-progress   → 查询模型成熟度进度
 */
@Slf4j
@RestController
@RequestMapping("/meridian")
@RequiredArgsConstructor
public class MeridianBaselineController {

    private final MeridianBaselineBuildService  baselineBuildService;
    private final MeridianModelProgressMapper   modelProgressMapper;

    /**
     * 手动触发指定用户的基线重建
     *
     * 支持两种模式：
     *   1. all=true：全量重建（12个时辰，通常由定时任务调用，此接口仅供调试/补跑）
     *   2. slot=XXX：重建指定时辰（如 CHEN）
     *
     * @param userId 用户ID
     * @param slot   目标时辰枚举名（all=false 时必填）
     * @param all    是否全量重建（true=忽略 slot 参数）
     * @return 重建结果描述（基线类型或错误信息）
     */
    @PostMapping("/baseline/rebuild")
    public ApiResponse<String> rebuildBaseline(
            @RequestParam Long userId,
            @RequestParam(required = false) String slot,
            @RequestParam(defaultValue = "false") boolean all) {

        LocalDate today = LocalDate.now();

        if (all) {
            log.info("全量基线重建触发 userId={}", userId);
            baselineBuildService.buildAllSlotsForUser(userId, today);
            return ApiResponse.success(null, "全部12个时辰基线重建已触发，请稍后查看进度");
        }

        if (slot == null || slot.isBlank()) {
            return ApiResponse.fail(400, "请提供 slot 参数（如 CHEN）或设置 all=true");
        }

        MeridianTimeSlotEnum slotEnum;
        try {
            slotEnum = MeridianTimeSlotEnum.valueOf(slot.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ApiResponse.fail(400, "时辰枚举值不合法：" + slot);
        }

        log.info("单时辰基线重建触发 userId={} slot={}", userId, slotEnum);
        UserMeridianBaseline baseline = baselineBuildService.buildOrRefreshBaseline(userId, slotEnum, today);
        String resultMsg = slotEnum.getDisplayName() + "基线重建完成，当前类型："
                + (baseline.getBaselineType() != null ? baseline.getBaselineType().getDisplayName() : "通用参考基线");
        return ApiResponse.success(resultMsg);
    }

    /**
     * 查询指定用户所有时辰的模型成熟度进度
     *
     * 模型成熟度反映个性化程度：
     *   0-40%   → 使用通用参考基线
     *   40-80%  → 已建立个人稳定基线
     *   80-100% → 已建立个人健康基线（最佳个性化）
     *
     * @param userId 用户ID
     * @return 各时辰进度列表（按子→丑→...→亥顺序）
     */
    @GetMapping("/model-progress")
    public ApiResponse<List<MeridianModelProgress>> getModelProgress(@RequestParam Long userId) {
        List<MeridianModelProgress> progressList = modelProgressMapper.selectAllByUser(userId);
        String msg = progressList.isEmpty()
                ? "该用户尚无模型进度记录，请先触发基线构建"
                : "共 " + progressList.size() + " 个时辰进度";
        return ApiResponse.success(progressList, msg);
    }
}
