package com.yinian.ziwushichen.domain.vo;

import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import lombok.Builder;
import lombok.Data;

/**
 * 时辰规则配置视图对象
 * 从 meridian_rule_config 加载并缓存，供评分服务使用
 * 包含各维度评分权重和预警阈值
 */
@Data
@Builder
public class SlotRuleConfigVO {

    /** 所属时辰（null 表示通用配置）*/
    private MeridianTimeSlotEnum meridianTimeSlot;

    // ===== 子评分权重（各项之和 = 1.0）=====
    /** 负荷评分权重 */
    private double weightLoad;
    /** 恢复健康评分权重 */
    private double weightRecovery;
    /** 血氧评分权重 */
    private double weightOxygen;
    /** 节律匹配评分权重 */
    private double weightRhythm;
    /** 基线偏差评分权重 */
    private double weightBaseline;

    // ===== 预警阈值 =====
    /** 心率过高预警阈值（bpm）*/
    private int hrAlertHighThreshold;
    /** 心率过低预警阈值（bpm）*/
    private int hrAlertLowThreshold;
    /** 血氧预警阈值（%）*/
    private double spo2AlertThreshold;

    /**
     * 构建默认通用配置（数据库未配置时的兜底值）
     * 权重均匀分配：负荷0.20 + 恢复0.25 + 血氧0.20 + 节律0.15 + 基线偏差0.20 = 1.00
     */
    public static SlotRuleConfigVO defaultConfig(MeridianTimeSlotEnum slot) {
        return SlotRuleConfigVO.builder()
                .meridianTimeSlot(slot)
                .weightLoad(0.20)
                .weightRecovery(0.25)
                .weightOxygen(0.20)
                .weightRhythm(0.15)
                .weightBaseline(0.20)
                .hrAlertHighThreshold(120)
                .hrAlertLowThreshold(40)
                .spo2AlertThreshold(94.0)
                .build();
    }
}
