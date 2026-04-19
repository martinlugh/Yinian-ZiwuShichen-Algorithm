package com.yinian.ziwushichen.common.constants;

/**
 * 子午时辰相关业务常量
 * 包含时辰边界、评分阈值、基线相关参数等固定配置值
 */
public final class MeridianConstants {

    private MeridianConstants() {}

    // ===== 时辰名称常量 =====
    /** 子时 23:00-01:00 — 胆经当令 */
    public static final String SLOT_ZI   = "ZI";
    /** 丑时 01:00-03:00 — 肝经当令 */
    public static final String SLOT_CHOU = "CHOU";
    /** 寅时 03:00-05:00 — 肺经当令 */
    public static final String SLOT_YIN  = "YIN";
    /** 卯时 05:00-07:00 — 大肠经当令 */
    public static final String SLOT_MAO  = "MAO";
    /** 辰时 07:00-09:00 — 胃经当令 */
    public static final String SLOT_CHEN = "CHEN";
    /** 巳时 09:00-11:00 — 脾经当令 */
    public static final String SLOT_SI   = "SI";
    /** 午时 11:00-13:00 — 心经当令 */
    public static final String SLOT_WU   = "WU";
    /** 未时 13:00-15:00 — 小肠经当令 */
    public static final String SLOT_WEI  = "WEI";
    /** 申时 15:00-17:00 — 膀胱经当令 */
    public static final String SLOT_SHEN = "SHEN";
    /** 酉时 17:00-19:00 — 肾经当令 */
    public static final String SLOT_YOU  = "YOU";
    /** 戌时 19:00-21:00 — 心包经当令 */
    public static final String SLOT_XU   = "XU";
    /** 亥时 21:00-23:00 — 三焦经当令 */
    public static final String SLOT_HAI  = "HAI";

    // ===== 评分边界 =====
    /** 综合评分满分 */
    public static final double SCORE_MAX = 100.0;
    /** 综合评分最低分 */
    public static final double SCORE_MIN = 0.0;

    /** 健康色状态：绿色阈值下限（>=此值为HEALTHY）*/
    public static final double COLOR_HEALTHY_THRESHOLD   = 80.0;
    /** 健康色状态：黄色阈值下限（>=此值为SUB_HEALTH，<HEALTHY阈值）*/
    public static final double COLOR_SUB_HEALTH_THRESHOLD = 60.0;
    /** 健康色状态：红色阈值下限（<此值为IMBALANCE_ALERT）*/
    public static final double COLOR_ALERT_THRESHOLD     = 60.0;

    // ===== 置信度相关 =====
    /** 数据点数量不足时触发DATA_INSUFFICIENT状态的最小阈值 */
    public static final int MIN_DATA_POINTS_FOR_EVAL = 3;
    /** 高置信度要求的最小数据点数量 */
    public static final int MIN_DATA_POINTS_HIGH_CONF = 10;
    /** rr间期列表最小有效长度 */
    public static final int MIN_RR_INTERVALS_COUNT = 5;

    // ===== 基线相关 =====
    /** 个人基线候选片段最少天数要求 */
    public static final int BASELINE_MIN_DAYS = 7;
    /** 个人基线候选片段最多天数（超出则滚动淘汰）*/
    public static final int BASELINE_MAX_DAYS = 30;
    /** 基线稳定性判定：连续达标天数 */
    public static final int BASELINE_STABLE_CONSECUTIVE_DAYS = 5;

    // ===== 生理指标正常范围（通用参考值）=====
    /** 静息心率正常下限（bpm）*/
    public static final int HR_NORMAL_MIN = 50;
    /** 静息心率正常上限（bpm）*/
    public static final int HR_NORMAL_MAX = 100;
    /** 血氧饱和度正常下限（%）*/
    public static final double SPO2_NORMAL_MIN = 95.0;
    /** 血氧饱和度正常上限（%）*/
    public static final double SPO2_NORMAL_MAX = 100.0;

    // ===== 时辰隔离规则 =====
    /**
     * 巳时（09:00-11:00）数据隔离窗口：
     * 08:30-09:00 的数据不得用于本时辰评估
     * 单位：分钟
     */
    public static final int SI_SLOT_ISOLATION_MINUTES = 30;
}
