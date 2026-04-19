package com.yinian.ziwushichen.common.enums;

import lombok.Getter;

import java.time.LocalTime;

/**
 * 子午流注时辰枚举
 * 按中医子午流注理论定义十二时辰及其对应的经络
 * 注意：子时跨越午夜，startHour=23，endHour=1（次日）
 */
@Getter
public enum MeridianTimeSlotEnum {

    /** 子时 23:00-01:00 胆经当令 */
    ZI("子时", 23, 1, "胆经", "足少阳胆经", "促进胆汁分泌，宜深度睡眠，忌熬夜伤胆气"),

    /** 丑时 01:00-03:00 肝经当令 */
    CHOU("丑时", 1, 3, "肝经", "足厥阴肝经", "肝脏排毒高峰，宜熟睡，忌饮酒、动怒"),

    /** 寅时 03:00-05:00 肺经当令 */
    YIN("寅时", 3, 5, "肺经", "手太阴肺经", "肺气分配全身气血，宜安静深眠，忌受寒"),

    /** 卯时 05:00-07:00 大肠经当令 */
    MAO("卯时", 5, 7, "大肠经", "手阳明大肠经", "大肠蠕动活跃，宜晨起排便，适度晨练"),

    /** 辰时 07:00-09:00 胃经当令 */
    CHEN("辰时", 7, 9, "胃经", "足阳明胃经", "胃气旺盛，宜按时早餐，忌空腹剧烈运动"),

    /** 巳时 09:00-11:00 脾经当令 */
    SI("巳时", 9, 11, "脾经", "足太阴脾经", "脾主运化，思维敏捷时段，宜专注工作学习"),

    /** 午时 11:00-13:00 心经当令 */
    WU("午时", 11, 13, "心经", "手少阴心经", "心气旺盛，宜小憩养心，忌过度兴奋激动"),

    /** 未时 13:00-15:00 小肠经当令 */
    WEI("未时", 13, 15, "小肠经", "手太阳小肠经", "小肠分清泌浊，宜午休后适量补水"),

    /** 申时 15:00-17:00 膀胱经当令 */
    SHEN("申时", 15, 17, "膀胱经", "足太阳膀胱经", "记忆力最佳时段，宜学习、运动，多饮水"),

    /** 酉时 17:00-19:00 肾经当令 */
    YOU("酉时", 17, 19, "肾经", "足少阴肾经", "肾精收藏，宜适度拉伸，忌剧烈运动耗肾气"),

    /** 戌时 19:00-21:00 心包经当令 */
    XU("戌时", 19, 21, "心包经", "手厥阴心包经", "心包护心，宜散步、冥想，避免情绪激动"),

    /** 亥时 21:00-23:00 三焦经当令 */
    HAI("亥时", 21, 23, "三焦经", "手少阳三焦经", "三焦通百脉，宜准备入睡，切忌熬夜");

    /** 时辰中文名称 */
    private final String displayName;
    /** 时辰开始小时（24小时制）*/
    private final int startHour;
    /** 时辰结束小时（24小时制，子时为次日1点）*/
    private final int endHour;
    /** 当令经络简称 */
    private final String meridian;
    /** 当令经络全称 */
    private final String meridianFull;
    /** 养生建议 */
    private final String healthTip;

    MeridianTimeSlotEnum(String displayName, int startHour, int endHour,
                          String meridian, String meridianFull, String healthTip) {
        this.displayName  = displayName;
        this.startHour    = startHour;
        this.endHour      = endHour;
        this.meridian     = meridian;
        this.meridianFull = meridianFull;
        this.healthTip    = healthTip;
    }

    /**
     * 根据 LocalTime 判断所属时辰
     * 子时（23:00-01:00）跨越午夜，特殊处理
     *
     * @param time 待判断的本地时间
     * @return 对应的时辰枚举，若无法匹配则返回null
     */
    public static MeridianTimeSlotEnum fromLocalTime(LocalTime time) {
        int hour = time.getHour();
        for (MeridianTimeSlotEnum slot : values()) {
            if (slot == ZI) {
                // 子时跨午夜：23:00<=hour 或 hour<1
                if (hour >= 23 || hour < 1) {
                    return slot;
                }
            } else {
                if (hour >= slot.startHour && hour < slot.endHour) {
                    return slot;
                }
            }
        }
        return null;
    }

    /**
     * 判断给定时间是否属于本时辰
     *
     * @param time 待判断时间
     * @return 是否属于本时辰
     */
    public boolean contains(LocalTime time) {
        return this == fromLocalTime(time);
    }
}
