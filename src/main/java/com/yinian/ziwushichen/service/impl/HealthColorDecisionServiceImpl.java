package com.yinian.ziwushichen.service.impl;

import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.domain.dto.ColorDecisionInput;
import com.yinian.ziwushichen.domain.dto.ColorDecisionResult;
import com.yinian.ziwushichen.domain.dto.ScoringResult;
import com.yinian.ziwushichen.service.HealthColorDecisionService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 健康色彩决策服务实现
 *
 * 防抖迟滞规则（防止颜色频繁闪烁）：
 *   颜色变差（绿→黄→红）：立即生效，1次即可
 *   红→黄降级：需要连续 3 次黄色读数
 *   红→绿降级：需要连续 5 次绿色读数（通常经过黄色过渡）
 *   黄→绿降级：需要连续 2 次绿色读数
 *
 * 严重异常触发的红色不受迟滞约束，但退出红色仍需满足连续次数要求
 */
@Service
public class HealthColorDecisionServiceImpl implements HealthColorDecisionService {

    /** 置信度低于此值时返回 DATA_INSUFFICIENT（灰色）*/
    private static final double MIN_CONFIDENCE_FOR_EVAL = 20.0;

    /** 综合分低于此值时初步判定为红色 */
    private static final double SCORE_RED_THRESHOLD    = 60.0;
    /** 综合分低于此值时初步判定为黄色 */
    private static final double SCORE_YELLOW_THRESHOLD = 80.0;

    @Override
    public ColorDecisionResult decide(ColorDecisionInput input) {
        ScoringResult scoring = input.getScoringResult();

        // === 优先级1：数据不足（灰色）===
        if (!input.isMinimumWindowReached()) {
            return buildResult(HealthColorStatusEnum.DATA_INSUFFICIENT,
                    "当前时辰有效数据窗口不足，评估暂停",
                    scoring.getMainDrivers(), false, input.getPreviousColorStatus());
        }
        if (input.getScoringResult().getConfidenceScore() < MIN_CONFIDENCE_FOR_EVAL) {
            return buildResult(HealthColorStatusEnum.DATA_INSUFFICIENT,
                    "置信度过低（" + (int) scoring.getConfidenceScore() + "分），结果不可信",
                    scoring.getMainDrivers(), false, input.getPreviousColorStatus());
        }
        // 巳时隔离期
        if (!input.isSiSlotIsolationCleared()) {
            return buildResult(HealthColorStatusEnum.DATA_INSUFFICIENT,
                    "巳时(09:00-09:30)数据隔离期，暂不评估",
                    scoring.getMainDrivers(), false, input.getPreviousColorStatus());
        }

        // === 优先级2：严重异常直接红色（不受迟滞约束）===
        List<String> criticals = scoring.getCriticalAbnormalities();
        if (criticals != null && !criticals.isEmpty()) {
            String reason = "严重生理异常触发失衡预警：" + criticals.get(0);
            return buildResult(HealthColorStatusEnum.IMBALANCE_ALERT, reason,
                    scoring.getMainDrivers(), false, input.getPreviousColorStatus());
        }

        // === 根据综合分确定基础颜色 ===
        HealthColorStatusEnum tentative = scoreTentativeColor(scoring.getOverallScore());

        // === 迟滞防抖处理 ===
        HealthColorStatusEnum previous = input.getPreviousColorStatus();
        if (previous == null || previous == HealthColorStatusEnum.DATA_INSUFFICIENT) {
            // 首次有效评估，直接采用
            return buildResult(tentative, buildFirstEvalReason(tentative, scoring),
                    scoring.getMainDrivers(), false, null);
        }

        int tentativeLevel = level(tentative);
        int previousLevel  = level(previous);

        if (tentativeLevel >= previousLevel) {
            // 颜色变差或持平 → 立即生效
            String reason = tentativeLevel > previousLevel
                    ? buildWorseReason(previous, tentative, scoring) : null;
            return buildResult(tentative, reason, scoring.getMainDrivers(), false, previous);
        }

        // 颜色变好 → 需要连续次数
        int required   = downgradeThreshold(previous, tentative);
        int consecutive = countConsecutive(tentative, input.getRecentColors());

        if (consecutive >= required) {
            String reason = buildBetterReason(previous, tentative, scoring, consecutive);
            return buildResult(tentative, reason, scoring.getMainDrivers(), false, previous);
        } else {
            // 迟滞锁定：保持当前颜色
            return buildResult(previous, null, scoring.getMainDrivers(), true, previous);
        }
    }

    /** 根据综合分映射基础颜色 */
    private HealthColorStatusEnum scoreTentativeColor(double score) {
        if (score >= SCORE_YELLOW_THRESHOLD) return HealthColorStatusEnum.HEALTHY;
        if (score >= SCORE_RED_THRESHOLD)    return HealthColorStatusEnum.SUB_HEALTH;
        return HealthColorStatusEnum.IMBALANCE_ALERT;
    }

    /** 颜色严重程度数值（越高越严重，灰色特殊处理为-1）*/
    private int level(HealthColorStatusEnum color) {
        return switch (color) {
            case DATA_INSUFFICIENT -> -1;
            case HEALTHY           ->  1;
            case SUB_HEALTH        ->  2;
            case IMBALANCE_ALERT   ->  3;
        };
    }

    /**
     * 颜色降级所需连续次数
     * RED→YELLOW: 3次；RED→GREEN: 5次；YELLOW→GREEN: 2次
     */
    private int downgradeThreshold(HealthColorStatusEnum from, HealthColorStatusEnum to) {
        if (from == HealthColorStatusEnum.IMBALANCE_ALERT && to == HealthColorStatusEnum.SUB_HEALTH) return 3;
        if (from == HealthColorStatusEnum.IMBALANCE_ALERT && to == HealthColorStatusEnum.HEALTHY)    return 5;
        if (from == HealthColorStatusEnum.SUB_HEALTH       && to == HealthColorStatusEnum.HEALTHY)   return 2;
        return 2;
    }

    /** 在历史颜色列表中，从最新往前统计连续等于或优于 target 的次数 */
    private int countConsecutive(HealthColorStatusEnum target, List<HealthColorStatusEnum> recent) {
        if (recent == null || recent.isEmpty()) return 0;
        int count = 0;
        int targetLevel = level(target);
        for (int i = recent.size() - 1; i >= 0; i--) {
            HealthColorStatusEnum c = recent.get(i);
            if (c == null || c == HealthColorStatusEnum.DATA_INSUFFICIENT) break;
            if (level(c) <= targetLevel) count++;
            else break;
        }
        return count;
    }

    private String buildFirstEvalReason(HealthColorStatusEnum color, ScoringResult s) {
        return switch (color) {
            case HEALTHY         -> "本时辰首次评估，综合评分" + (int) s.getOverallScore() + "分，状态良好";
            case SUB_HEALTH      -> "本时辰首次评估，综合评分" + (int) s.getOverallScore() + "分，部分指标轻度偏离";
            case IMBALANCE_ALERT -> "本时辰首次评估，综合评分" + (int) s.getOverallScore() + "分，进入失衡预警状态";
            default              -> null;
        };
    }

    private String buildWorseReason(HealthColorStatusEnum from, HealthColorStatusEnum to, ScoringResult s) {
        return from.getDisplayName() + " → " + to.getDisplayName()
                + "（综合评分" + (int) s.getOverallScore() + "分"
                + (s.getMainDrivers() != null && !s.getMainDrivers().isEmpty()
                    ? "，主因：" + s.getMainDrivers().get(0) : "") + "）";
    }

    private String buildBetterReason(HealthColorStatusEnum from, HealthColorStatusEnum to,
                                      ScoringResult s, int consecutive) {
        return from.getDisplayName() + " → " + to.getDisplayName()
                + "（连续" + consecutive + "次评分改善，综合评分" + (int) s.getOverallScore() + "分）";
    }

    private ColorDecisionResult buildResult(HealthColorStatusEnum color, String reason,
                                             List<String> drivers, boolean locked,
                                             HealthColorStatusEnum previous) {
        String changeReason = (previous != null && previous != color) ? reason : null;
        if (previous == null && reason != null) changeReason = reason;  // 首次评估也记录
        return ColorDecisionResult.builder()
                .healthColorStatus(color)
                .colorChangeReason(changeReason)
                .mainDrivers(drivers)
                .hysteresisLocked(locked)
                .build();
    }
}
