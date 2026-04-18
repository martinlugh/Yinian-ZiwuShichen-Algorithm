package com.yinian.ziwushichen.common.enums;

import lombok.Getter;

/**
 * 情绪状态枚举
 * 由可穿戴设备或用户自报采集，用于心率变异性分析和时辰评估的情绪修正因子
 */
@Getter
public enum EmotionStateEnum {

    /** 平静放松 — 基准情绪状态，评分修正系数为1.0 */
    CALM("平静", 1.0),

    /** 愉悦积极 — 轻微正向激活，评分修正系数为0.95 */
    HAPPY("愉悦", 0.95),

    /** 焦虑紧张 — 交感神经激活，对HRV产生负向影响，评分修正系数为0.85 */
    ANXIOUS("焦虑", 0.85),

    /** 悲伤低落 — 副交感抑制，轻度负向影响，评分修正系数为0.90 */
    SAD("悲伤", 0.90),

    /** 愤怒激动 — 强交感激活，对心率和血压影响显著，评分修正系数为0.80 */
    ANGRY("愤怒", 0.80),

    /** 疲惫倦怠 — 能量耗竭状态，与设备疲劳评分联合使用，评分修正系数为0.88 */
    FATIGUED("疲惫", 0.88),

    /** 未知/用户未填写，不参与情绪修正，修正系数为1.0 */
    UNKNOWN("未知", 1.0);

    /** 中文显示名称 */
    private final String displayName;
    /**
     * 情绪对评估评分的修正系数
     * 1.0=无修正，<1.0=负向影响，应用于综合评分计算阶段
     */
    private final double scoreCorrectionFactor;

    EmotionStateEnum(String displayName, double scoreCorrectionFactor) {
        this.displayName           = displayName;
        this.scoreCorrectionFactor = scoreCorrectionFactor;
    }

    /**
     * 判断该情绪状态是否需要参与评分修正（排除UNKNOWN）
     *
     * @return 是否参与修正
     */
    public boolean isEffective() {
        return this != UNKNOWN;
    }
}
