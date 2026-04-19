-- 子午流注算法 - 演示数据初始化
-- 包含：演示用户、12时辰通用参考基线、模型进度初始记录
-- 参考值来源：MeridianBaselineBuildServiceImpl.getGeneralReferenceValues()
-- 执行前提：建表SQL已执行，meridian_rule_config 已初始化

-- =========================================================
-- 1. 演示用户（userId = 1001）
-- =========================================================
INSERT INTO user_profile
    (id, user_code, nickname, gender, birth_date, height_cm, weight_kg,
     device_id, device_model, status, deleted, create_time, update_time)
VALUES
(1001, 'U1001', '演示用户', 'M', '1990-06-15', 175.0, 70.0,
 'DEMO_DEVICE_001', 'SmartWatch Pro', 1, 0, NOW(), NOW());

-- =========================================================
-- 2. 12时辰通用参考基线（userId = 1001，GENERAL_REFERENCE）
-- hr: [hrMean, hrStd]  spo2: [spo2Mean, spo2Std]  hrv: [rmssdMean, rmssdStd]
-- lowerBound = mean - 2*std, upperBound = mean + 2*std
-- 子/丑/寅: hr=[62,8]  spo2=[98,1.2]  hrv=[42,15]
-- 卯:       hr=[68,9]  spo2=[98,1.2]  hrv=[35,12]
-- 辰/巳:    hr=[72/74,10] spo2=[97.5,1.3] hrv=[30/28,11]
-- 午:       hr=[75,10] spo2=[97.5,1.3] hrv=[27,10]
-- 未/申:    hr=[73/74,10] spo2=[97.5,1.3] hrv=[28,11]
-- 酉:       hr=[72,9]  spo2=[97.5,1.2] hrv=[30,11]
-- 戌:       hr=[70,9]  spo2=[97.8,1.2] hrv=[33,12]
-- 亥:       hr=[67,8]  spo2=[98,1.2]   hrv=[37,13]
-- =========================================================
INSERT INTO user_meridian_baseline
    (id, user_id, meridian_time_slot, baseline_type, version, is_current, based_on_days,
     data_start_date, data_end_date,
     hr_mean, hr_std, hr_lower_bound, hr_upper_bound,
     spo2_mean, spo2_std, spo2_lower_bound,
     hrv_rmssd_mean, hrv_rmssd_std,
     stress_mean, fatigue_mean, recovery_mean,
     remark, deleted, create_time, update_time)
VALUES
-- 子时（23:00-01:00）
(2001001, 1001, 'ZI',   'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 62.0, 8.0, 46.0, 78.0, 98.0, 1.2, 95.6, 42.0, 15.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 丑时（01:00-03:00）
(2001002, 1001, 'CHOU', 'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 62.0, 8.0, 46.0, 78.0, 98.0, 1.2, 95.6, 42.0, 15.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 寅时（03:00-05:00）
(2001003, 1001, 'YIN',  'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 62.0, 8.0, 46.0, 78.0, 98.0, 1.2, 95.6, 42.0, 15.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 卯时（05:00-07:00）
(2001004, 1001, 'MAO',  'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 68.0, 9.0, 50.0, 86.0, 98.0, 1.2, 95.6, 35.0, 12.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 辰时（07:00-09:00）
(2001005, 1001, 'CHEN', 'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 72.0, 10.0, 52.0, 92.0, 97.5, 1.3, 94.9, 30.0, 11.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 巳时（09:00-11:00）
(2001006, 1001, 'SI',   'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 74.0, 10.0, 54.0, 94.0, 97.5, 1.3, 94.9, 28.0, 11.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 午时（11:00-13:00）
(2001007, 1001, 'WU',   'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 75.0, 10.0, 55.0, 95.0, 97.5, 1.3, 94.9, 27.0, 10.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 未时（13:00-15:00）
(2001008, 1001, 'WEI',  'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 73.0, 10.0, 53.0, 93.0, 97.5, 1.3, 94.9, 28.0, 11.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 申时（15:00-17:00）
(2001009, 1001, 'SHEN', 'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 74.0, 10.0, 54.0, 94.0, 97.5, 1.3, 94.9, 28.0, 11.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 酉时（17:00-19:00）
(2001010, 1001, 'YOU',  'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 72.0, 9.0, 54.0, 90.0, 97.5, 1.2, 95.1, 30.0, 11.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 戌时（19:00-21:00）
(2001011, 1001, 'XU',   'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 70.0, 9.0, 52.0, 88.0, 97.8, 1.2, 95.4, 33.0, 12.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW()),

-- 亥时（21:00-23:00）
(2001012, 1001, 'HAI',  'GENERAL_REFERENCE', 1, 1, 0, CURDATE(), CURDATE(),
 67.0, 8.0, 51.0, 83.0, 98.0, 1.2, 95.6, 37.0, 13.0, 50.0, 50.0, 60.0,
 '通用医学参考基线，尚无足够个人历史数据', 0, NOW(), NOW());

-- =========================================================
-- 3. 模型成熟度初始进度（userId = 1001，12个时辰，初始=通用参考基线）
-- =========================================================
INSERT INTO meridian_model_progress
    (id, user_id, meridian_time_slot, current_baseline_type, current_baseline_id,
     accumulated_eligible_days, accumulated_high_quality_days,
     personal_stable_baseline_ready, personal_healthy_baseline_ready,
     consecutive_stable_days, model_maturity_percent,
     last_baseline_update_date, deleted, create_time, update_time)
VALUES
(3001001, 1001, 'ZI',   'GENERAL_REFERENCE', 2001001, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001002, 1001, 'CHOU', 'GENERAL_REFERENCE', 2001002, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001003, 1001, 'YIN',  'GENERAL_REFERENCE', 2001003, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001004, 1001, 'MAO',  'GENERAL_REFERENCE', 2001004, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001005, 1001, 'CHEN', 'GENERAL_REFERENCE', 2001005, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001006, 1001, 'SI',   'GENERAL_REFERENCE', 2001006, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001007, 1001, 'WU',   'GENERAL_REFERENCE', 2001007, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001008, 1001, 'WEI',  'GENERAL_REFERENCE', 2001008, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001009, 1001, 'SHEN', 'GENERAL_REFERENCE', 2001009, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001010, 1001, 'YOU',  'GENERAL_REFERENCE', 2001010, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001011, 1001, 'XU',   'GENERAL_REFERENCE', 2001011, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW()),
(3001012, 1001, 'HAI',  'GENERAL_REFERENCE', 2001012, 0, 0, 0, 0, 0, 0.0, CURDATE(), 0, NOW(), NOW());
