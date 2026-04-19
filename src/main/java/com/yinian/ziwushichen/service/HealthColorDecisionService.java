package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.domain.dto.ColorDecisionInput;
import com.yinian.ziwushichen.domain.dto.ColorDecisionResult;

/**
 * 健康色彩决策服务接口
 * 根据评分结果和历史颜色状态决定最终健康色彩，并实现防抖迟滞机制
 *
 * 优先级规则：
 *   1. 数据不足（灰色）→ 数据不满足最小窗口或巳时隔离期内
 *   2. 严重异常 → 直接红色，不受迟滞约束
 *   3. 灰色/红色优先于黄色/绿色
 *   4. 变差（绿→黄→红）立即生效
 *   5. 变好（红→黄→绿）需连续 N 次满足才降级（N 由降幅决定）
 */
public interface HealthColorDecisionService {

    /**
     * 决策最终颜色状态
     *
     * @param input 决策输入（评分结果、窗口状态、历史颜色）
     * @return 决策结果（最终颜色、变化原因、是否被迟滞锁定）
     */
    ColorDecisionResult decide(ColorDecisionInput input);
}
