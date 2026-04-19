package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.yinian.ziwushichen.common.enums.BaselineTypeEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户子午时辰基线实体
 * 存储用户在特定时辰的个人生理基线值（均值、标准差、参考范围）
 * 每个用户每个时辰保留一条当前生效基线，历史版本通过版本号区分
 */
@Data
@TableName("user_meridian_baseline")
public class UserMeridianBaseline {

    /** 基线记录ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联用户ID */
    private Long userId;

    /** 所属时辰 */
    @TableField("meridian_time_slot")
    private MeridianTimeSlotEnum meridianTimeSlot;

    /** 基线类型 */
    @TableField("baseline_type")
    private BaselineTypeEnum baselineType;

    /** 基线版本号（同一用户同一时辰基线更新时递增）*/
    private Integer version;

    /** 是否当前生效版本：1=是，0=否 */
    private Integer isCurrent;

    /** 基线计算使用的天数 */
    private Integer basedOnDays;

    /** 基线数据起始日期 */
    private LocalDate dataStartDate;

    /** 基线数据截止日期 */
    private LocalDate dataEndDate;

    // ===== 心率基线 =====
    /** 心率基线均值（bpm）*/
    private Double hrMean;
    /** 心率基线标准差 */
    private Double hrStd;
    /** 心率基线下限（均值-2倍标准差）*/
    private Double hrLowerBound;
    /** 心率基线上限（均值+2倍标准差）*/
    private Double hrUpperBound;

    // ===== 血氧基线 =====
    /** 血氧基线均值（%）*/
    private Double spo2Mean;
    /** 血氧基线标准差 */
    private Double spo2Std;
    /** 血氧基线下限 */
    private Double spo2LowerBound;

    // ===== HRV基线 =====
    /** HRV-RMSSD基线均值（毫秒）*/
    private Double hrvRmssdMean;
    /** HRV-RMSSD基线标准差 */
    private Double hrvRmssdStd;

    // ===== 压力/疲劳/恢复基线 =====
    /** 设备压力评分基线均值 */
    private Double stressMean;
    /** 设备疲劳评分基线均值 */
    private Double fatigueMean;
    /** 设备恢复评分基线均值 */
    private Double recoveryMean;

    /** 备注（如基线降级原因）*/
    private String remark;

    /** 是否删除：0=未删除，1=已删除 */
    @TableLogic
    private Integer deleted;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
