package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.ActivitySceneEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备活动量原始数据实体
 * 存储步数、卡路里等活动数据，用于时辰负荷评分和场景识别
 */
@Data
@TableName("device_activity_raw")
public class DeviceActivityRaw {

    /** 记录ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 设备ID */
    private String deviceId;

    /** 步数（该采集周期内的累计步数）*/
    private Integer stepCount;

    /** 卡路里消耗（kcal，该采集周期内）*/
    private Double calorieBurn;

    /**
     * 活动场景（设备识别或用户标注）
     * 用于判断数据是否适合纳入基线候选
     */
    @TableField("activity_scene")
    private ActivitySceneEnum activityScene;

    /** 采集时间 */
    private LocalDateTime measureTime;

    /** 所属时辰（写入时确定，不得跨时辰查询）*/
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 采集周期时长（分钟，如5分钟采一次则填5）*/
    private Integer periodMinutes;

    /** 是否删除：0=未删除，1=已删除 */
    @TableLogic
    private Integer deleted;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
