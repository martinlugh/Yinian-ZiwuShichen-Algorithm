package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.domain.dto.BaselineFilterInput;
import com.yinian.ziwushichen.domain.dto.BaselineFilterResult;

/**
 * 基线健康过滤服务接口
 * 评估一个时辰快照片段是否满足纳入个人基线的质量标准
 *
 * 过滤维度：
 *   1. 生理稳定性（心率 CV、SPO2 最低值、HRV RMSSD）
 *   2. 自主神经/恢复状态（设备恢复/压力/疲劳评分）
 *   3. 活动干扰程度（活动场景、步数、卡路里）
 *   4. 时辰生理合理性（特定时辰的 HR/HRV 期望范围）
 */
public interface BaselineHealthFilterService {

    /**
     * 对一个时辰聚合快照进行基线候选资格过滤
     *
     * @param input 基线过滤输入（来自 MeridianWindowSnapshot 的聚合统计）
     * @return 过滤结果（合格等级、健康得分、拒绝原因、可贡献基线类型）
     */
    BaselineFilterResult filter(BaselineFilterInput input);
}
