package com.yinian.ziwushichen.domain.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 摘要文本生成服务输出
 * 三段中文文本，均不包含诊断性语言
 */
@Data
@Builder
public class TextSummaryOutput {

    /**
     * 西医生理状态摘要
     * 用现代生理学语言描述当前身体指标状况
     * 禁止使用"患有"、"疾病"、"诊断"等医疗诊断语言
     * 红色状态必须包含"失衡预警状态"字样
     */
    private String medicalSummary;

    /**
     * 中医时辰养生摘要
     * 结合当令经络和时辰理论解读当前身体状态
     * 以现代生理逻辑为主，中医理论为辅助增强
     */
    private String tcmMeridianSummary;

    /**
     * 行动建议
     * 具体、可执行的健康行为建议（如"散步5分钟"而非"注意休息"）
     * 根据颜色状态调整建议的紧迫程度
     */
    private String actionAdvice;
}
