package com.yinian.ziwushichen.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户档案实体
 * 存储用户基本信息，为个性化基线计算提供生理参数背景
 */
@Data
@TableName("user_profile")
public class UserProfile {

    /** 用户ID（雪花算法）*/
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 用户业务编号（对外暴露，非数据库主键）*/
    private String userCode;

    /** 用户昵称 */
    private String nickname;

    /** 性别：M=男，F=女，U=未知 */
    private String gender;

    /** 出生日期（用于年龄相关基线调整）*/
    private LocalDate birthDate;

    /** 身高（cm，用于BMI计算）*/
    private Double heightCm;

    /** 体重（kg，用于BMI计算）*/
    private Double weightKg;

    /** 设备ID（绑定的可穿戴设备）*/
    private String deviceId;

    /** 设备品牌型号 */
    private String deviceModel;

    /** 状态：1=启用，0=禁用 */
    private Integer status;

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
