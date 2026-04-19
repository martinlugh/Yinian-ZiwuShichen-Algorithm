package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.ActivitySceneEnum;
import lombok.Builder;
import lombok.Data;

/**
 * 活动场景识别服务输出结果
 * 包含场景分类结果及分类置信度、判断依据，供下游基线过滤和评估使用
 */
@Data
@Builder
public class ActivitySceneResult {

    /** 识别出的活动场景 */
    private ActivitySceneEnum activityScene;

    /**
     * 场景识别置信度（0.0-1.0）
     * 1.0=高置信，0.5以下=结果存疑
     */
    private double sceneConfidence;

    /** 是否适合纳入基线候选（直接透传自枚举）*/
    private boolean baselineEligible;

    /** 主要判断依据描述（中文，用于日志和透明度）*/
    private String classifyReason;

    /**
     * 心率分级标签
     * NORMAL=正常，ELEVATED=偏高，HIGH=高，LOW=偏低
     */
    private String hrLevel;

    /**
     * 活动强度标签（辅助信息）
     * SEDENTARY=久坐/静息，LIGHT=轻度，MODERATE=中度，INTENSE=剧烈
     */
    private String activityIntensityLevel;
}
