package com.yinian.ziwushichen.domain.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动数据上报请求体
 * 用于独立上报步数、卡路里等活动量数据（不触发实时评估）
 */
@Data
public class DeviceActivityRequest {

    /** 用户ID（必填）*/
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /** 设备ID（必填）*/
    @NotBlank(message = "设备ID不能为空")
    private String deviceId;

    /**
     * 采集周期内步数（可为空，空视为0）
     */
    @Min(value = 0, message = "步数不能为负数")
    @Max(value = 99999, message = "步数超出合理范围")
    private Integer stepCount;

    /**
     * 采集周期内卡路里消耗（kcal，可为空）
     */
    @DecimalMin(value = "0.0", message = "卡路里消耗不能为负数")
    private Double calorieBurn;

    /**
     * 活动场景（ActivitySceneEnum 枚举名，可选）
     * 不填时由系统根据 vitals 数据自动识别
     */
    private String activityScene;

    /**
     * 采集时间（必填）
     * 用于时辰归属判断，不得晚于当前时间
     */
    @NotNull(message = "采集时间不能为空")
    @PastOrPresent(message = "采集时间不能晚于当前时间")
    private LocalDateTime measureTime;

    /**
     * 采集周期时长（分钟，默认5分钟）
     * 用于将步数/卡路里归一化为每分钟值
     */
    @Min(value = 1, message = "采集周期最少1分钟")
    @Max(value = 120, message = "采集周期最多120分钟")
    private Integer periodMinutes = 5;
}
