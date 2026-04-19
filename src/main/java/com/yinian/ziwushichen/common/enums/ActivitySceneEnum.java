package com.yinian.ziwushichen.common.enums;

import lombok.Getter;

/**
 * 活动场景枚举
 * 描述用户在数据采集时段的活动状态，用于排除运动伪差和场景修正
 */
@Getter
public enum ActivitySceneEnum {

    /** 静息状态 — 坐卧安静，生理数据最具参考价值 */
    RESTING("静息", true, "生理数据可信度最高"),

    /** 轻度活动 — 散步、轻微家务，数据可用但需轻度修正 */
    LIGHT_ACTIVITY("轻度活动", true, "心率轻微升高，数据需轻度修正"),

    /** 中度运动 — 快走、慢跑，心率明显升高，需标记并修正 */
    MODERATE_EXERCISE("中度运动", false, "心率显著升高，不宜用于基线采集"),

    /** 剧烈运动 — 高强度训练，数据不适用于当前时辰评估 */
    INTENSE_EXERCISE("剧烈运动", false, "运动伪差严重，排除出时辰评估"),

    /** 睡眠状态 — 深度睡眠或浅睡，适用于子时、丑时、寅时数据分析 */
    SLEEPING("睡眠", true, "夜间时辰专属场景，HRV数据高质量"),

    /** 午休小睡 — 短暂日间睡眠（通常20-60分钟），HRV数据可参考 */
    NAP("午休小睡", true, "短暂午休，心率稳定，可纳入日间基线候选"),

    /** 刚醒静息 — 从睡眠中刚醒来，交感神经逐步激活，数据处于过渡状态 */
    WAKE_REST("刚醒静息", false, "睡醒过渡期，心率和HRV尚未稳定，低权重参考"),

    /** 扰动恢复中 — 睡眠或休息被干扰，HRV异常波动，不适合纳入基线 */
    DISTURBED_RECOVERY("扰动恢复", false, "休息质量差或睡眠中断，数据波动大，排除基线"),

    /** 运动后恢复 — 运动结束后心率逐步下降阶段，交感仍部分激活 */
    POST_ACTIVITY_RECOVERY("运动后恢复", false, "运动结束后恢复阶段，心率偏高但下降中，不适合纳入基线"),

    /** 餐后状态 — 进食30分钟内，心率和代谢受餐食影响 */
    POST_MEAL("餐后", false, "消化应激状态，数据需标记"),

    /** 未知场景 — 设备无法识别或用户未标注 */
    UNKNOWN("未知", false, "场景不明，不参与基线候选");

    /** 中文显示名称 */
    private final String displayName;
    /** 是否适合纳入基线候选计算 */
    private final boolean baselineEligible;
    /** 场景说明 */
    private final String remark;

    ActivitySceneEnum(String displayName, boolean baselineEligible, String remark) {
        this.displayName      = displayName;
        this.baselineEligible = baselineEligible;
        this.remark           = remark;
    }
}
