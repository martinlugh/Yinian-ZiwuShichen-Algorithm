package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.domain.request.MeridianEvalRequest;
import com.yinian.ziwushichen.domain.response.MeridianEvalResponse;

/**
 * 时辰实时健康评估服务接口
 * 编排原始数据持久化、窗口聚合、场景识别、评分、颜色决策、文本生成全流程
 * 每次设备数据上报调用一次，返回本轮评估结果
 */
public interface MeridianRealtimeEvaluateService {

    /**
     * 执行一次完整的实时评估流程
     *
     * @param request 设备上报请求（含心率、血氧、RR间期、活动数据、采集时间）
     * @return 完整评估响应（含7维度评分、颜色状态、三段摘要文本）
     */
    MeridianEvalResponse evaluate(MeridianEvalRequest request);
}
