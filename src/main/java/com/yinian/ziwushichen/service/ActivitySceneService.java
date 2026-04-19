package com.yinian.ziwushichen.service;

import com.yinian.ziwushichen.domain.dto.ActivitySceneClassifyInput;
import com.yinian.ziwushichen.domain.dto.ActivitySceneResult;

/**
 * 活动场景识别服务接口
 * 根据设备上报的心率、步数、卡路里、压力/恢复评分等特征，自动识别用户当前活动场景
 * 场景结果供基线过滤服务使用，决定数据是否适合纳入基线候选
 */
public interface ActivitySceneService {

    /**
     * 对单次数据采集点进行活动场景分类
     *
     * @param input 场景识别输入（心率、步数、卡路里、设备评分、时辰等）
     * @return 场景识别结果（场景类型、置信度、判断依据）
     */
    ActivitySceneResult classify(ActivitySceneClassifyInput input);
}
