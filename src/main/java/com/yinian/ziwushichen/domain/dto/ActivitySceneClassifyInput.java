package com.yinian.ziwushichen.domain.dto;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Builder;
import lombok.Data;

/**
 * 活动场景识别服务输入参数
 * 由原始设备数据中提取关键特征字段，传入 ActivitySceneService 进行场景分类
 */
@Data
@Builder
public class ActivitySceneClassifyInput {

    /** 关联用户ID */
    private Long userId;

    /** 当前心率（bpm），必填 */
    private Integer heartRate;

    /** 采集周期内步数，可为 null（缺省视为 0）*/
    private Integer stepCount;

    /** 采集周期内卡路里消耗（kcal），可为 null */
    private Double calorieBurn;

    /** 设备压力评分（0-100），可为 null（缺省按中性值50处理）*/
    private Double deviceStressScore;

    /** 设备恢复评分（0-100），可为 null（缺省按中性值50处理）*/
    private Double deviceRecoveryScore;

    /** 设备疲劳评分（0-100），可为 null */
    private Double deviceFatigueScore;

    /**
     * 采集周期时长（分钟）
     * 用于将步数/卡路里归一化为每分钟值，默认按5分钟处理
     */
    private Integer periodMinutes;

    /** 所属时辰（用于夜间场景判断）*/
    private MeridianTimeSlotEnum meridianTimeSlot;
}
