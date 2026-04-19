# 子午流注算法 API 示例

> 所有接口均带 context-path `/api`，端口默认 `8080`。
> `Content-Type: application/json`

---

## 1. POST /api/device/data/vitals — 上报生理数据并触发实时评估

**请求：**
```bash
curl -X POST http://localhost:8080/api/device/data/vitals \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1001,
    "deviceId": "DEMO_DEVICE_001",
    "heartRate": 74,
    "spo2": 97.8,
    "hrvRmssd": 31.5,
    "deviceStressScore": 42.0,
    "deviceFatigueScore": 38.0,
    "deviceRecoveryScore": 65.0,
    "rrIntervals": [820, 815, 830, 825, 818],
    "measureTime": "2026-04-19T10:15:00"
  }'
```

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userId": 1001,
    "meridianTimeSlot": "SI",
    "slotDisplayName": "巳时",
    "meridianOrgan": "脾经",
    "slotStart": "2026-04-19T09:00:00",
    "slotEnd": "2026-04-19T11:00:00",
    "overallScore": 82.5,
    "loadScore": 85.0,
    "recoveryScore": 78.0,
    "oxygenScore": 90.0,
    "rhythmScore": 80.0,
    "baselineScore": 83.0,
    "healthColor": "HEALTHY",
    "healthColorDisplay": "健康",
    "usedBaselineType": "GENERAL_REFERENCE",
    "personalizedBaseline": false,
    "modelMaturityPercent": 0.0,
    "mainDrivers": ["心率平稳", "血氧达标"],
    "medicalSummary": "巳时脾经当令，当前心率74bpm在参考范围内，血氧97.8%良好，整体状态健康。",
    "tcmMeridianSummary": "巳时脾经当令，气血运化旺盛，宜保持专注，避免过度思虑耗伤脾气。",
    "briefSummary": "巳时脾经当令，当前心率74bpm在参考范围内",
    "primaryAdvice": "建议保持当前活动节奏，适当补充水分",
    "nearSlotEnd": false,
    "measureTime": "2026-04-19T10:15:00"
  }
}
```

---

## 2. POST /api/device/data/activity — 上报活动数据

**请求：**
```bash
curl -X POST http://localhost:8080/api/device/data/activity \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1001,
    "deviceId": "DEMO_DEVICE_001",
    "stepCount": 850,
    "calorieBurn": 42.5,
    "activityScene": "WALKING",
    "measureTime": "2026-04-19T10:15:00",
    "periodMinutes": 5
  }'
```

**响应：**
```json
{
  "code": 200,
  "message": "活动数据已记录",
  "data": 1923847561234567890
}
```

---

## 3. GET /api/meridian/realtime/current — 查询当前时辰最新评估结果

**请求：**
```bash
curl "http://localhost:8080/api/meridian/realtime/current?userId=1001"
```

**响应（有数据）：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userId": 1001,
    "meridianTimeSlot": "SI",
    "slotDisplayName": "巳时",
    "meridianOrgan": "脾经",
    "overallScore": 82.5,
    "healthColor": "HEALTHY",
    "healthColorDisplay": "健康",
    "personalizedBaseline": false,
    "modelMaturityPercent": 0.0,
    "briefSummary": "巳时脾经当令，当前心率74bpm在参考范围内",
    "primaryAdvice": "建议保持当前活动节奏，适当补充水分",
    "measureTime": "2026-04-19T10:15:00"
  }
}
```

**响应（无数据）：**
```json
{
  "code": 404,
  "message": "当前时辰（巳时）暂无评估数据，请先上报设备数据",
  "data": null
}
```

---

## 4. GET /api/meridian/summary/timeslot — 查询指定时辰汇总

**请求：**
```bash
curl "http://localhost:8080/api/meridian/summary/timeslot?userId=1001&date=2026-04-19&slot=SI"
```

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 4567890123456789,
    "userId": 1001,
    "summaryDate": "2026-04-19",
    "meridianTimeSlot": "SI",
    "avgOverallScore": 81.3,
    "avgLoadScore": 83.0,
    "avgRecoveryScore": 77.5,
    "avgOxygenScore": 89.0,
    "avgRhythmScore": 79.0,
    "avgBaselineScore": 82.0,
    "finalColor": "HEALTHY",
    "recordCount": 6,
    "validRecordCount": 6,
    "timeslotHealthSummary": "巳时脾经当令，本时辰整体表现健康。心率平稳，血氧良好...",
    "summaryStatus": 1,
    "createTime": "2026-04-19T11:01:05"
  }
}
```

---

## 5. GET /api/meridian/summary/daily — 查询当日所有时辰汇总

**请求：**
```bash
curl "http://localhost:8080/api/meridian/summary/daily?userId=1001&date=2026-04-19"
```

**响应：**
```json
{
  "code": 200,
  "message": "共 3 条时辰汇总记录",
  "data": [
    { "meridianTimeSlot": "CHEN", "finalColor": "HEALTHY", "avgOverallScore": 79.2, ... },
    { "meridianTimeSlot": "SI",   "finalColor": "HEALTHY", "avgOverallScore": 81.3, ... },
    { "meridianTimeSlot": "WU",   "finalColor": "SUB_HEALTH", "avgOverallScore": 67.1, ... }
  ]
}
```

---

## 6. POST /api/meridian/baseline/rebuild — 手动触发基线重建

**请求（重建单个时辰）：**
```bash
curl -X POST "http://localhost:8080/api/meridian/baseline/rebuild?userId=1001&slot=SI"
```

**请求（全量重建12个时辰）：**
```bash
curl -X POST "http://localhost:8080/api/meridian/baseline/rebuild?userId=1001&all=true"
```

**响应（单时辰）：**
```json
{
  "code": 200,
  "message": "success",
  "data": "巳时基线重建完成，当前类型：通用参考基线"
}
```

**响应（全量）：**
```json
{
  "code": 200,
  "message": "全部12个时辰基线重建已触发，请稍后查看进度",
  "data": null
}
```

---

## 7. GET /api/meridian/model-progress — 查询模型成熟度进度

**请求：**
```bash
curl "http://localhost:8080/api/meridian/model-progress?userId=1001"
```

**响应：**
```json
{
  "code": 200,
  "message": "共 12 个时辰进度",
  "data": [
    {
      "meridianTimeSlot": "ZI",
      "currentBaselineType": "GENERAL_REFERENCE",
      "modelMaturityPercent": 0.0,
      "accumulatedEligibleDays": 0,
      "personalStableBaselineReady": 0,
      "personalHealthyBaselineReady": 0
    },
    {
      "meridianTimeSlot": "SI",
      "currentBaselineType": "PERSONAL_STABLE",
      "modelMaturityPercent": 55.0,
      "accumulatedEligibleDays": 8,
      "personalStableBaselineReady": 1,
      "personalHealthyBaselineReady": 0
    }
  ]
}
```

---

## 8. GET /api/meridian/rule-config/list — 查询规则配置

**请求：**
```bash
curl "http://localhost:8080/api/meridian/rule-config/list"
```

**响应（截取）：**
```json
{
  "code": 200,
  "message": "共返回 12 个时辰规则配置",
  "data": {
    "ZI": {
      "weightLoad": 0.10,
      "weightRecovery": 0.40,
      "weightOxygen": 0.20,
      "weightRhythm": 0.15,
      "weightBaseline": 0.15,
      "hrAlertHighThreshold": 100,
      "hrAlertLowThreshold": 45,
      "spo2AlertThreshold": 95.0
    },
    "WU": {
      "weightLoad": 0.30,
      "weightRecovery": 0.15,
      "weightOxygen": 0.20,
      "weightRhythm": 0.15,
      "weightBaseline": 0.20,
      "hrAlertHighThreshold": 130,
      "hrAlertLowThreshold": 55,
      "spo2AlertThreshold": 94.5
    }
  }
}
```

**刷新配置缓存：**
```bash
curl -X POST "http://localhost:8080/api/meridian/rule-config/refresh"
```

**响应：**
```json
{
  "code": 200,
  "message": "规则配置缓存已刷新",
  "data": null
}
```
