# 子午流注健康评估算法 - 启动与测试指南

## 1. 环境要求

| 组件 | 版本 |
|------|------|
| JDK  | 17+  |
| Maven | 3.8+ |
| MySQL | 8.0+ |

---

## 2. 数据库初始化

### 2.1 创建数据库

```sql
CREATE DATABASE IF NOT EXISTS yinian_ziwushichen
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE yinian_ziwushichen;
```

### 2.2 建表

项目中无自动建表 SQL，需根据各 `@TableName` 实体手动建表，或使用以下建表顺序：

```
user_profile
meridian_rule_config
user_meridian_baseline
meridian_model_progress
device_vital_raw
device_activity_raw
meridian_window_snapshot
baseline_candidate_segment
meridian_realtime_result
meridian_timeslot_summary
```

建议根据 `domain/entity/` 下各实体类字段生成 DDL（可使用 IDE 的 JPA/MyBatis 工具或 `SHOW CREATE TABLE` 导出已有库结构）。

### 2.3 初始化规则配置（必须）

```bash
mysql -u root -p yinian_ziwushichen < src/main/resources/sql/init_rule_config.sql
```

此文件插入 12 个时辰的评估权重和阈值配置。服务启动时 `@PostConstruct` 会自动将其加载到内存缓存，若此表为空会报错。

### 2.4 初始化演示数据（可选）

```bash
mysql -u root -p yinian_ziwushichen < src/main/resources/sql/demo_data.sql
```

插入演示用户（userId=1001）、12 时辰通用参考基线、模型进度初始记录。执行后可直接测试所有接口而无需先触发基线重建。

---

## 3. 配置 application.yml

核心配置项（`src/main/resources/application.yml`）：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/yinian_ziwushichen?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root        # 修改为实际用户名
    password: root        # 修改为实际密码
```

其他可按需调整的配置项：

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `server.port` | 8080 | 服务端口 |
| `server.servlet.context-path` | `/api` | 所有接口前缀 |
| `mybatis-plus.configuration.log-impl` | stdout | 生产环境建议去掉 |
| `logging.level.com.yinian.ziwushichen` | debug | 生产环境改为 info |

---

## 4. 编译与启动

```bash
# 编译
mvn clean package -DskipTests

# 启动
java -jar target/yinian-ziwushichen-*.jar

# 或使用 Maven 直接启动（开发环境）
mvn spring-boot:run
```

启动成功标志（日志中应出现）：

```
[实时评估调度] 系统心跳 时间=HH:mm:ss 当前时辰=XX时 ...
```

首次启动时 `@PostConstruct` 会自动加载规则配置缓存，若 `meridian_rule_config` 表为空会出现警告但不中断启动（使用默认权重）。

---

## 5. 接口测试顺序

> 完整示例见 `src/main/resources/sql/api_examples.md`

### 步骤 1：验证规则配置已加载

```bash
curl "http://localhost:8080/api/meridian/rule-config/list"
```

预期：返回 12 个时辰的权重配置（非空）。

### 步骤 2：（如未执行 demo_data.sql）触发基线重建

```bash
curl -X POST "http://localhost:8080/api/meridian/baseline/rebuild?userId=1001&all=true"
```

预期：返回 `"全部12个时辰基线重建已触发"` — 因无历史数据，将为所有时辰构建通用参考基线。

### 步骤 3：查看模型成熟度进度

```bash
curl "http://localhost:8080/api/meridian/model-progress?userId=1001"
```

预期：12 个时辰均显示 `currentBaselineType: "GENERAL_REFERENCE"`, `modelMaturityPercent: 0.0`。

### 步骤 4：上报生理数据（核心功能）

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
    "rrIntervals": [820, 815, 830],
    "measureTime": "2026-04-19T10:15:00"
  }'
```

预期：返回包含 `healthColor`（HEALTHY/SUB_HEALTH/IMBALANCE_ALERT）、`overallScore`、中医时辰解读文本的完整评估结果。

### 步骤 5：查询当前时辰实时结果

```bash
curl "http://localhost:8080/api/meridian/realtime/current?userId=1001"
```

预期：返回步骤 4 上报后的最新评估摘要。

### 步骤 6：查询时辰汇总（需等待调度任务执行或手动模拟）

时辰汇总由 `TimeslotSummaryScheduler` 在各时辰结束后 1 分钟自动触发。
测试时可在 `01:01/03:01/.../23:01` 时刻观察日志，或直接查询已有汇总：

```bash
curl "http://localhost:8080/api/meridian/summary/timeslot?userId=1001&date=2026-04-19&slot=SI"
curl "http://localhost:8080/api/meridian/summary/daily?userId=1001&date=2026-04-19"
```

---

## 6. 定时任务说明

| 任务 | 触发时间 | 说明 |
|------|----------|------|
| `BaselineRebuildScheduler` | 每日 02:30 | 为所有启用用户重建 12 时辰基线 |
| `TimeslotSummaryScheduler` | 01:01/03:01/.../23:01 | 时辰结束 1 分钟后汇总上一时辰数据 |
| `MeridianEvalScheduler` | 每 5 分钟 | 系统心跳日志，输出当前时辰状态 |

调度任务需 `@EnableScheduling` 已在启动类上注解（已完成）。

---

## 7. 预期行为说明

### 评估颜色规则（含抗抖动迟滞）

| 颜色 | 分数范围 | 升级条件 |
|------|----------|----------|
| HEALTHY | ≥80 | — |
| SUB_HEALTH | 60-79 | RED→YELLOW 需连续 3 次 |
| IMBALANCE_ALERT | <60 | RED→GREEN 需连续 5 次；YELLOW→GREEN 需连续 2 次 |
| DATA_INSUFFICIENT | 无有效窗口数据 | — |

### 基线优先级

```
PERSONAL_HEALTHY（30天内≥5天优质）
    > PERSONAL_STABLE（14天内≥3天合格）
    > GENERAL_REFERENCE（通用参考值兜底）
```

新用户或数据不足时始终使用通用参考基线，评估结果中 `personalizedBaseline=false`。

### 巳时特殊窗口规则

巳时（09:00-11:00）前 30 分钟（09:00-09:30）的数据使用 **累计窗口**（仅取该段），
09:30 后切换为标准 30 分钟滑动窗口。这是脾经当令时辰的特殊处理规则。

### 子时跨午夜处理

子时横跨 23:00-01:00，时辰汇总日期以 **23:00 所在自然日** 为准（前一天）。
