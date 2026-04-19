package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.domain.dto.TextSummaryInput;
import com.yinian.ziwushichen.domain.dto.TextSummaryOutput;

/**
 * 摘要文本生成服务接口
 * 产出三段中文文本：西医摘要、中医时辰摘要、行动建议
 *
 * 约束：
 *   - 禁止使用诊断性语言（"患有"、"疾病"、"确诊"等）
 *   - 红色状态文本必须包含"失衡预警状态"字样
 *   - 以现代生理学为主，中医时辰理论为辅助增强
 *   - 建议应具体可执行，避免"注意休息"等模糊表述
 */
public interface SummaryTextHelperService {

    /**
     * 生成三段摘要文本
     *
     * @param input 文本生成输入（颜色、评分、窗口数据、时辰等）
     * @return 三段输出文本
     */
    TextSummaryOutput generateSummary(TextSummaryInput input);
}
