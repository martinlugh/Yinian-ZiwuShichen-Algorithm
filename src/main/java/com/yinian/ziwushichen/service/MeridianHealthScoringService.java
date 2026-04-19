package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.domain.dto.ScoringInput;
import com.yinian.ziwushichen.domain.dto.ScoringResult;

/**
 * 子午时辰健康评分服务接口
 * 纯计算层，无数据库依赖，接收所有必要数据后输出 7 个维度评分及驱动因素
 *
 * 评分规则：
 *   - 所有分值范围 0-100，越高越健康
 *   - 使用个人基线进行相对偏差评估，无基线时使用通用参考阈值
 *   - 评分权重从 meridian_rule_config 加载，支持按时辰差异化配置
 */
public interface MeridianHealthScoringService {

    /**
     * 执行健康评分
     *
     * @param input 评分输入（含窗口聚合数据、基线、场景、时辰配置）
     * @return 评分结果（7 个维度评分 + 驱动因素 + 严重异常标记）
     */
    ScoringResult score(ScoringInput input);
}
