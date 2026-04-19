-- ============================================================
-- 宜年子午时辰健康评估系统 — 数据库初始化脚本
-- 数据库版本：MySQL 8.x
-- 字符集：utf8mb4 / utf8mb4_unicode_ci
-- 所有字段、索引均附中文注释
-- ============================================================

CREATE DATABASE IF NOT EXISTS yinian_ziwushichen
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE yinian_ziwushichen;

-- ============================================================
-- 1. 用户档案表  user_profile
-- ============================================================
DROP TABLE IF EXISTS user_profile;
CREATE TABLE user_profile
(
    id           BIGINT       NOT NULL COMMENT '用户ID（雪花算法生成）',
    user_code    VARCHAR(32)  NOT NULL COMMENT '用户业务编号（对外暴露，非数据库主键）',
    nickname     VARCHAR(64)           COMMENT '用户昵称',
    gender       CHAR(1)      NOT NULL DEFAULT 'U' COMMENT '性别：M=男，F=女，U=未知',
    birth_date   DATE                  COMMENT '出生日期（用于年龄相关基线调整）',
    height_cm    DECIMAL(5, 1)         COMMENT '身高（cm，用于BMI计算）',
    weight_kg    DECIMAL(5, 1)         COMMENT '体重（kg，用于BMI计算）',
    device_id    VARCHAR(64)           COMMENT '绑定的可穿戴设备ID',
    device_model VARCHAR(128)          COMMENT '设备品牌型号',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1=启用，0=禁用',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除，1=已删除',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_code (user_code),
    KEY idx_device_id (device_id),
    KEY idx_status_deleted (status, deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '用户档案表';

-- ============================================================
-- 2. 设备生命体征原始数据表  device_vital_raw
-- 高频写入表，单用户日均数据量约 288-1440 条（5-10分钟一次）
-- ============================================================
DROP TABLE IF EXISTS device_vital_raw;
CREATE TABLE device_vital_raw
(
    id                    BIGINT       NOT NULL COMMENT '记录ID（雪花算法）',
    user_id               BIGINT       NOT NULL COMMENT '关联用户ID',
    device_id             VARCHAR(64)  NOT NULL COMMENT '设备ID',
    heart_rate            SMALLINT              COMMENT '心率（bpm，范围20-300）',
    spo2                  DECIMAL(5, 2)         COMMENT '血氧饱和度（%，范围50-100）',
    rr_intervals          TEXT                  COMMENT 'RR间期序列（JSON数组，毫秒，示例：[820,810,835]）',
    emotion_state         VARCHAR(32)           COMMENT '情绪状态（EmotionStateEnum枚举名）',
    device_stress_score   DECIMAL(5, 2)         COMMENT '设备压力评分（0-100，厂商算法输出）',
    device_fatigue_score  DECIMAL(5, 2)         COMMENT '设备疲劳评分（0-100，厂商算法输出）',
    device_recovery_score DECIMAL(5, 2)         COMMENT '设备恢复评分（0-100，厂商算法输出）',
    measure_time          DATETIME     NOT NULL COMMENT '采集时间（设备本地时间，精确到秒）',
    meridian_time_slot    VARCHAR(16)  NOT NULL COMMENT '所属时辰（MeridianTimeSlotEnum枚举名，写入时确定）',
    data_quality_flag     TINYINT      NOT NULL DEFAULT 1 COMMENT '数据质量标记：1=有效，0=存疑（信号弱/运动伪差）',
    deleted               TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除，1=已删除',
    create_time           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '服务器写入时间',
    PRIMARY KEY (id),
    KEY idx_user_slot_time (user_id, meridian_time_slot, measure_time) COMMENT '时辰内查询主索引，严禁跨时辰扫描',
    KEY idx_user_measure_time (user_id, measure_time) COMMENT '用户时间范围查询',
    KEY idx_device_time (device_id, measure_time) COMMENT '设备维度查询'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '设备生命体征原始数据表（高频写入）';

-- ============================================================
-- 3. 设备活动量原始数据表  device_activity_raw
-- ============================================================
DROP TABLE IF EXISTS device_activity_raw;
CREATE TABLE device_activity_raw
(
    id                 BIGINT       NOT NULL COMMENT '记录ID（雪花算法）',
    user_id            BIGINT       NOT NULL COMMENT '关联用户ID',
    device_id          VARCHAR(64)  NOT NULL COMMENT '设备ID',
    step_count         INT                   COMMENT '该采集周期内累计步数',
    calorie_burn       DECIMAL(7, 2)         COMMENT '卡路里消耗（kcal，该采集周期内）',
    activity_scene     VARCHAR(32)           COMMENT '活动场景（ActivitySceneEnum枚举名）',
    measure_time       DATETIME     NOT NULL COMMENT '采集时间',
    meridian_time_slot VARCHAR(16)  NOT NULL COMMENT '所属时辰（写入时确定，不得跨时辰查询）',
    period_minutes     TINYINT               COMMENT '采集周期时长（分钟，如5分钟采一次则填5）',
    deleted            TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=未删除，1=已删除',
    create_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_slot_time (user_id, meridian_time_slot, measure_time),
    KEY idx_user_measure_time (user_id, measure_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '设备活动量原始数据表';

-- ============================================================
-- 4. 时辰窗口快照表  meridian_window_snapshot
-- 每个时辰结束后聚合生成，不可变记录
-- ============================================================
DROP TABLE IF EXISTS meridian_window_snapshot;
CREATE TABLE meridian_window_snapshot
(
    id                        BIGINT        NOT NULL COMMENT '快照ID（雪花算法）',
    user_id                   BIGINT        NOT NULL COMMENT '关联用户ID',
    snapshot_date             DATE          NOT NULL COMMENT '快照所属日期',
    meridian_time_slot        VARCHAR(16)   NOT NULL COMMENT '所属时辰',
    slot_start_time           DATETIME      NOT NULL COMMENT '时辰开始时间',
    slot_end_time             DATETIME      NOT NULL COMMENT '时辰结束时间',
    valid_heart_rate_count    SMALLINT               COMMENT '有效心率数据点数量',
    avg_heart_rate            DECIMAL(6, 2)          COMMENT '平均心率（bpm）',
    max_heart_rate            DECIMAL(6, 2)          COMMENT '最大心率（bpm）',
    min_heart_rate            DECIMAL(6, 2)          COMMENT '最小心率（bpm）',
    avg_spo2                  DECIMAL(5, 2)          COMMENT '平均血氧饱和度（%）',
    min_spo2                  DECIMAL(5, 2)          COMMENT '最低血氧饱和度（%）',
    hrv_rmssd                 DECIMAL(8, 3)          COMMENT 'HRV-RMSSD（RR间期均方根，毫秒）',
    hrv_sdnn                  DECIMAL(8, 3)          COMMENT 'HRV-SDNN（RR间期标准差，毫秒）',
    avg_device_stress_score   DECIMAL(5, 2)          COMMENT '平均设备压力评分（0-100）',
    avg_device_fatigue_score  DECIMAL(5, 2)          COMMENT '平均设备疲劳评分（0-100）',
    avg_device_recovery_score DECIMAL(5, 2)          COMMENT '平均设备恢复评分（0-100）',
    total_step_count          INT                    COMMENT '时辰内累计步数',
    total_calorie_burn        DECIMAL(8, 2)          COMMENT '时辰内累计卡路里消耗（kcal）',
    dominant_emotion_state    VARCHAR(32)            COMMENT '主要情绪状态（出现频次最高的枚举名）',
    data_completeness         DECIMAL(4, 3)          COMMENT '数据完整度（0.000-1.000，有效数据占时辰时长比例）',
    snapshot_status           TINYINT       NOT NULL DEFAULT 0 COMMENT '快照状态：0=生成中，1=已完成，2=数据不足跳过',
    remark                    VARCHAR(512)           COMMENT '备注（如数据不足原因）',
    deleted                   TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time               DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time               DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date_slot (user_id, snapshot_date, meridian_time_slot) COMMENT '同一用户同一天同一时辰只有一条快照',
    KEY idx_user_date (user_id, snapshot_date),
    KEY idx_snapshot_status (snapshot_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '时辰窗口快照表（时辰结束后聚合生成，不可变）';

-- ============================================================
-- 5. 基线候选片段表  baseline_candidate_segment
-- 与 meridian_window_snapshot 1:1，记录各快照的基线候选评估结果
-- ============================================================
DROP TABLE IF EXISTS baseline_candidate_segment;
CREATE TABLE baseline_candidate_segment
(
    id                      BIGINT        NOT NULL COMMENT '记录ID（雪花算法）',
    user_id                 BIGINT        NOT NULL COMMENT '关联用户ID',
    snapshot_id             BIGINT        NOT NULL COMMENT '关联时辰窗口快照ID',
    segment_date            DATE          NOT NULL COMMENT '所属日期',
    meridian_time_slot      VARCHAR(16)   NOT NULL COMMENT '所属时辰',
    eligibility_level       VARCHAR(32)   NOT NULL COMMENT '候选合格等级（BaselineEligibilityLevelEnum）',
    used_in_baseline        TINYINT       NOT NULL DEFAULT 0 COMMENT '是否已纳入基线计算：0=未纳入，1=已纳入',
    completeness_score      DECIMAL(5, 2)          COMMENT '数据完整度得分（0-100）',
    stability_score         DECIMAL(5, 2)          COMMENT '数据稳定性得分（0-100）',
    scene_score             DECIMAL(5, 2)          COMMENT '场景适宜性得分（0-100）',
    overall_candidate_score DECIMAL(5, 2)          COMMENT '综合候选质量得分（0-100）',
    ineligible_reason       VARCHAR(512)           COMMENT '不合格原因（INELIGIBLE时填写）',
    deleted                 TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_snapshot (snapshot_id) COMMENT '每个快照只有一个候选评估',
    KEY idx_user_slot_date (user_id, meridian_time_slot, segment_date) COMMENT '基线构建查询主索引',
    KEY idx_user_slot_eligibility (user_id, meridian_time_slot, eligibility_level) COMMENT '按合格等级筛选候选',
    KEY idx_used_in_baseline (used_in_baseline)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '基线候选片段评估表（每条对应一个时辰快照的基线适用性评估）';

-- ============================================================
-- 6. 用户子午时辰基线表  user_meridian_baseline
-- 每个用户每个时辰保留一条当前生效基线，历史版本通过 version 区分
-- ============================================================
DROP TABLE IF EXISTS user_meridian_baseline;
CREATE TABLE user_meridian_baseline
(
    id                  BIGINT        NOT NULL COMMENT '基线记录ID（雪花算法）',
    user_id             BIGINT        NOT NULL COMMENT '关联用户ID',
    meridian_time_slot  VARCHAR(16)   NOT NULL COMMENT '所属时辰',
    baseline_type       VARCHAR(32)   NOT NULL COMMENT '基线类型（BaselineTypeEnum）',
    version             INT           NOT NULL DEFAULT 1 COMMENT '基线版本号（同用户同时辰更新时递增）',
    is_current          TINYINT       NOT NULL DEFAULT 1 COMMENT '是否当前生效版本：1=是，0=否',
    based_on_days       SMALLINT               COMMENT '基线计算使用的天数',
    data_start_date     DATE                   COMMENT '基线数据起始日期',
    data_end_date       DATE                   COMMENT '基线数据截止日期',
    -- 心率基线
    hr_mean             DECIMAL(6, 2)          COMMENT '心率基线均值（bpm）',
    hr_std              DECIMAL(6, 2)          COMMENT '心率基线标准差',
    hr_lower_bound      DECIMAL(6, 2)          COMMENT '心率基线下限（均值-2倍标准差）',
    hr_upper_bound      DECIMAL(6, 2)          COMMENT '心率基线上限（均值+2倍标准差）',
    -- 血氧基线
    spo2_mean           DECIMAL(5, 2)          COMMENT '血氧基线均值（%）',
    spo2_std            DECIMAL(5, 2)          COMMENT '血氧基线标准差',
    spo2_lower_bound    DECIMAL(5, 2)          COMMENT '血氧基线下限',
    -- HRV基线
    hrv_rmssd_mean      DECIMAL(8, 3)          COMMENT 'HRV-RMSSD基线均值（毫秒）',
    hrv_rmssd_std       DECIMAL(8, 3)          COMMENT 'HRV-RMSSD基线标准差',
    -- 压力/疲劳/恢复基线
    stress_mean         DECIMAL(5, 2)          COMMENT '设备压力评分基线均值',
    fatigue_mean        DECIMAL(5, 2)          COMMENT '设备疲劳评分基线均值',
    recovery_mean       DECIMAL(5, 2)          COMMENT '设备恢复评分基线均值',
    remark              VARCHAR(512)           COMMENT '备注（如基线降级原因）',
    deleted             TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user_slot_current (user_id, meridian_time_slot, is_current) COMMENT '查询当前生效基线主索引',
    KEY idx_user_slot_version (user_id, meridian_time_slot, version)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '用户子午时辰个人基线表（含历史版本）';

-- ============================================================
-- 7. 时辰评估规则配置表  meridian_rule_config
-- ============================================================
DROP TABLE IF EXISTS meridian_rule_config;
CREATE TABLE meridian_rule_config
(
    id                    BIGINT        NOT NULL COMMENT '规则配置ID（雪花算法）',
    meridian_time_slot    VARCHAR(16)            COMMENT '所属时辰（NULL=通用配置）',
    config_key            VARCHAR(64)   NOT NULL COMMENT '配置键（唯一标识）',
    config_value          TEXT                   COMMENT '配置值（JSON格式）',
    description           VARCHAR(256)           COMMENT '配置描述',
    weight_load           DECIMAL(4, 3)          COMMENT '负荷评分权重（0-1）',
    weight_recovery       DECIMAL(4, 3)          COMMENT '恢复健康评分权重（0-1）',
    weight_oxygen         DECIMAL(4, 3)          COMMENT '血氧评分权重（0-1）',
    weight_rhythm         DECIMAL(4, 3)          COMMENT '节律匹配评分权重（0-1）',
    weight_baseline       DECIMAL(4, 3)          COMMENT '基线偏差评分权重（0-1）',
    hr_alert_high_threshold    SMALLINT           COMMENT '心率过高预警阈值（bpm）',
    hr_alert_low_threshold     SMALLINT           COMMENT '心率过低预警阈值（bpm）',
    spo2_alert_threshold  DECIMAL(5, 2)          COMMENT '血氧预警阈值（%）',
    version               INT           NOT NULL DEFAULT 1 COMMENT '配置版本号',
    status                TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1=启用，0=禁用',
    deleted               TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_slot_key (meridian_time_slot, config_key) COMMENT '时辰+配置键唯一',
    KEY idx_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '时辰评估规则配置表（支持动态调整，无需发版）';

-- ============================================================
-- 8. 时辰实时评估结果表  meridian_realtime_result
-- 高频写入，每次数据上报对应一条结果
-- ============================================================
DROP TABLE IF EXISTS meridian_realtime_result;
CREATE TABLE meridian_realtime_result
(
    id                       BIGINT        NOT NULL COMMENT '评估结果ID（雪花算法）',
    user_id                  BIGINT        NOT NULL COMMENT '关联用户ID',
    vital_raw_id             BIGINT                 COMMENT '关联生命体征原始数据ID',
    activity_raw_id          BIGINT                 COMMENT '关联活动数据ID（可为空）',
    meridian_time_slot       VARCHAR(16)   NOT NULL COMMENT '所属时辰',
    measure_time             DATETIME      NOT NULL COMMENT '评估触发时间（设备采集时间）',
    -- 核心评分输出
    overall_score            DECIMAL(6, 2)          COMMENT '综合健康评分（0-100）',
    load_score               DECIMAL(6, 2)          COMMENT '负荷评分（0-100）',
    recovery_health_score    DECIMAL(6, 2)          COMMENT '恢复健康评分（0-100）',
    oxygen_score             DECIMAL(6, 2)          COMMENT '血氧评分（0-100）',
    rhythm_match_score       DECIMAL(6, 2)          COMMENT '节律匹配评分（0-100）',
    baseline_deviation_score DECIMAL(6, 2)          COMMENT '基线偏差评分（0-100，100=无偏差）',
    confidence_score         DECIMAL(6, 2)          COMMENT '置信度评分（0-100）',
    confidence_level         VARCHAR(32)            COMMENT '置信度等级（ConfidenceLevelEnum）',
    -- 健康色彩状态（非医疗诊断）
    health_color_status      VARCHAR(32)   NOT NULL COMMENT '健康色彩状态（HealthColorStatusEnum）',
    -- 文本输出
    main_drivers             TEXT                   COMMENT '主要驱动因素（JSON数组，如["心率偏高","HRV降低"]）',
    color_change_reason      VARCHAR(512)           COMMENT '颜色变化原因（与上次评估颜色不同时填写）',
    medical_summary          TEXT                   COMMENT '西医生理状态摘要（非诊断）',
    tcm_meridian_summary     TEXT                   COMMENT '中医时辰养生摘要（结合当令经络）',
    action_advice            TEXT                   COMMENT '行动建议（具体可执行）',
    -- 基线使用情况
    used_baseline_id         BIGINT                 COMMENT '本次评估使用的基线ID',
    used_baseline_type       VARCHAR(32)            COMMENT '本次评估使用的基线类型名称',
    deleted                  TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time              DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_slot_time (user_id, meridian_time_slot, measure_time) COMMENT '用户时辰时间查询主索引',
    KEY idx_user_measure_time (user_id, measure_time),
    KEY idx_health_color (health_color_status),
    KEY idx_vital_raw (vital_raw_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '时辰实时评估结果表（高频写入，每次数据上报一条）';

-- ============================================================
-- 9. 时辰健康汇总表  meridian_timeslot_summary
-- 时辰结束后生成，一用户每天每时辰最多一条
-- ============================================================
DROP TABLE IF EXISTS meridian_timeslot_summary;
CREATE TABLE meridian_timeslot_summary
(
    id                          BIGINT        NOT NULL COMMENT '汇总记录ID（雪花算法）',
    user_id                     BIGINT        NOT NULL COMMENT '关联用户ID',
    summary_date                DATE          NOT NULL COMMENT '汇总所属日期',
    meridian_time_slot          VARCHAR(16)   NOT NULL COMMENT '所属时辰',
    eval_count                  SMALLINT               COMMENT '本时辰参与汇总的实时评估次数',
    avg_overall_score           DECIMAL(6, 2)          COMMENT '综合评分均值',
    avg_load_score              DECIMAL(6, 2)          COMMENT '负荷评分均值',
    avg_recovery_health_score   DECIMAL(6, 2)          COMMENT '恢复健康评分均值',
    avg_oxygen_score            DECIMAL(6, 2)          COMMENT '血氧评分均值',
    avg_rhythm_match_score      DECIMAL(6, 2)          COMMENT '节律匹配评分均值',
    avg_baseline_deviation_score DECIMAL(6, 2)         COMMENT '基线偏差评分均值',
    avg_confidence_score        DECIMAL(6, 2)          COMMENT '置信度评分均值',
    final_health_color_status   VARCHAR(32)            COMMENT '时辰最终健康色彩状态',
    final_overall_score         DECIMAL(6, 2)          COMMENT '时辰最终综合评分（含时序权重修正）',
    timeslot_health_summary     TEXT                   COMMENT '时辰健康摘要（中西医结合）',
    timeslot_action_advice      TEXT                   COMMENT '时辰核心行动建议',
    summary_status              TINYINT       NOT NULL DEFAULT 0 COMMENT '汇总状态：0=待生成，1=已完成，2=数据不足',
    deleted                     TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time                 DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time                 DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date_slot (user_id, summary_date, meridian_time_slot) COMMENT '同用户同天同时辰唯一',
    KEY idx_user_date (user_id, summary_date),
    KEY idx_summary_status (summary_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '时辰健康汇总表（时辰结束后聚合，一用户每天每时辰最多一条）';

-- ============================================================
-- 10. 时辰模型成熟度进度表  meridian_model_progress
-- 追踪每个用户每个时辰的个人化建模进度
-- ============================================================
DROP TABLE IF EXISTS meridian_model_progress;
CREATE TABLE meridian_model_progress
(
    id                              BIGINT        NOT NULL COMMENT '进度记录ID（雪花算法）',
    user_id                         BIGINT        NOT NULL COMMENT '关联用户ID',
    meridian_time_slot              VARCHAR(16)   NOT NULL COMMENT '所属时辰',
    accumulated_eligible_days       SMALLINT      NOT NULL DEFAULT 0 COMMENT '已积累合格候选天数',
    accumulated_high_quality_days   SMALLINT      NOT NULL DEFAULT 0 COMMENT '已积累优质候选天数',
    personal_healthy_baseline_ready TINYINT       NOT NULL DEFAULT 0 COMMENT '个人健康基线是否已建立：0=否，1=是',
    personal_stable_baseline_ready  TINYINT       NOT NULL DEFAULT 0 COMMENT '个人稳定基线是否已建立：0=否，1=是',
    current_baseline_type           VARCHAR(32)            COMMENT '当前生效基线类型名称',
    current_baseline_id             BIGINT                 COMMENT '当前生效基线ID',
    last_baseline_update_date       DATE                   COMMENT '最近一次基线更新日期',
    consecutive_stable_days         SMALLINT      NOT NULL DEFAULT 0 COMMENT '连续稳定达标天数（用于判断稳定基线条件）',
    model_maturity_percent          DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT '模型成熟度百分比（0-100，100=完全个性化）',
    deleted                         TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time                     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time                     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_slot (user_id, meridian_time_slot) COMMENT '每个用户每个时辰唯一一条进度记录',
    KEY idx_user_id (user_id),
    KEY idx_current_baseline_type (current_baseline_type)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '时辰模型成熟度进度表（追踪各时辰个人化建模进度）';
