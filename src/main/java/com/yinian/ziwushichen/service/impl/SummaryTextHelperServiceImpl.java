package com.yinian.ziwushichen.service.impl;

import com.yinian.ziwushichen.common.enums.HealthColorStatusEnum;
import com.yinian.ziwushichen.common.enums.MeridianTimeSlotEnum;
import com.yinian.ziwushichen.domain.dto.*;
import com.yinian.ziwushichen.service.SummaryTextHelperService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 摘要文本生成服务实现
 * 根据颜色状态、评分维度、时辰上下文产出三段中文文本
 * 遵循"现代生理学优先，中医时辰理论增强"的输出策略
 */
@Service
public class SummaryTextHelperServiceImpl implements SummaryTextHelperService {

    @Override
    public TextSummaryOutput generateSummary(TextSummaryInput input) {
        return TextSummaryOutput.builder()
                .medicalSummary(buildMedicalSummary(input))
                .tcmMeridianSummary(buildTcmSummary(input))
                .actionAdvice(buildActionAdvice(input))
                .build();
    }

    // ========== 西医生理摘要 ==========

    private String buildMedicalSummary(TextSummaryInput input) {
        HealthColorStatusEnum color  = input.getHealthColorStatus();
        ScoringResult         score  = input.getScoringResult();
        WindowAggregateData   data   = input.getWindowData();
        MeridianTimeSlotEnum  slot   = input.getMeridianTimeSlot();
        boolean isSummary = input.isTimeslotSummaryMode();
        String slotName   = slot.getDisplayName();
        String prefix     = isSummary ? slotName + "时辰结束评估：" : slotName + "时辰当前状态：";

        return switch (color) {
            case DATA_INSUFFICIENT -> prefix + "当前时辰数据采集不足，评估结果暂不可用，请确保设备正常佩戴。";

            case HEALTHY -> {
                String hrStr  = data.getAvgHeartRate() != null ? "心率" + fmt1(data.getAvgHeartRate()) + "bpm" : "心率正常";
                String spo2Str = data.getAvgSpo2() != null ? "血氧" + fmt1(data.getAvgSpo2()) + "%" : "血氧正常";
                String rmssdStr = (data.getAvgRmssd() != null && data.getAvgRmssd() > 0)
                        ? "、HRV RMSSD " + fmt0(data.getAvgRmssd()) + "ms" : "";
                yield prefix + hrStr + "、" + spo2Str + rmssdStr
                        + "，自主神经调节平稳，负荷与恢复状态良好。";
            }

            case SUB_HEALTH -> {
                String drivers = driversStr(score.getMainDrivers(), 2);
                String loadTip = score.getLoadScore() < 60 ? "当前身体负担偏重，" : "";
                String recTip  = score.getRecoveryHealthScore() < 60 ? "恢复能力轻度下降，" : "";
                yield prefix + loadTip + recTip
                        + (drivers.isEmpty() ? "部分生理指标出现轻度偏离" : "主要表现为" + drivers)
                        + "，综合评分" + fmt0(score.getOverallScore()) + "分，建议适当关注。";
            }

            case IMBALANCE_ALERT -> {
                String drivers = driversStr(score.getMainDrivers(), 3);
                List<String> criticals = score.getCriticalAbnormalities();
                String critStr = (criticals != null && !criticals.isEmpty())
                        ? "检测到" + criticals.get(0) + "，" : "";
                yield prefix + "当前处于【失衡预警状态】。" + critStr
                        + (drivers.isEmpty() ? "多项指标明显偏离" : "主要表现：" + drivers)
                        + "。综合评分" + fmt0(score.getOverallScore()) + "分。"
                        + "本评估结果不构成医疗诊断，如症状持续或加重，请及时就医。";
            }
        };
    }

    // ========== 中医时辰摘要 ==========

    private String buildTcmSummary(TextSummaryInput input) {
        HealthColorStatusEnum color = input.getHealthColorStatus();
        MeridianTimeSlotEnum  slot  = input.getMeridianTimeSlot();
        ScoringResult         score = input.getScoringResult();
        String slotName    = slot.getDisplayName();
        String meridian    = slot.getMeridian();
        String healthTip   = slot.getHealthTip();
        String meridianFull = slot.getMeridianFull();

        if (color == HealthColorStatusEnum.DATA_INSUFFICIENT) {
            return slotName + "时辰" + meridian + "当令，数据采集中，稍后可查看时辰养生建议。";
        }

        return switch (color) {
            case DATA_INSUFFICIENT -> slotName + "时辰" + meridian + "当令，数据采集中，稍后可查看时辰养生建议。";

            case HEALTHY -> slotName + "时辰" + meridian + "（" + meridianFull + "）当令，"
                    + "当前生理节律与时辰特性吻合，" + rhythmDesc(slot, score)
                    + "。养生要点：" + healthTip;

            case SUB_HEALTH -> slotName + "时辰" + meridian + "当令，"
                    + "气机运行出现轻度扰动，" + subHealthTcmDesc(slot, score)
                    + "。调养建议：" + lightAdjustTip(slot);

            case IMBALANCE_ALERT -> slotName + "时辰" + meridian + "当令，"
                    + "当前" + meridian + "经气机运行出现明显扰动，"
                    + alertTcmDesc(slot, score)
                    + "。当前状态为失衡预警，非中医诊断。建议：" + urgentTip(slot);
        };
    }

    // ========== 行动建议 ==========

    private String buildActionAdvice(TextSummaryInput input) {
        HealthColorStatusEnum color = input.getHealthColorStatus();
        ScoringResult         score = input.getScoringResult();
        MeridianTimeSlotEnum  slot  = input.getMeridianTimeSlot();

        return switch (color) {
            case DATA_INSUFFICIENT -> "请确保设备贴合手腕，保持静止1-3分钟，系统将在积累足够数据后自动评估。";

            case HEALTHY -> buildHealthyAdvice(slot, score);

            case SUB_HEALTH -> buildSubHealthAdvice(slot, score);

            case IMBALANCE_ALERT -> buildAlertAdvice(slot, score);
        };
    }

    // ========== 细化建议生成 ==========

    private String buildHealthyAdvice(MeridianTimeSlotEnum slot, ScoringResult score) {
        String base = switch (slot) {
            case ZI, CHOU, YIN -> "保持当前睡眠状态，避免起夜活动，让身体在深度修复阶段得到充分休息。";
            case MAO            -> "可进行5-10分钟轻度伸展或散步，配合规律早餐，激活当日能量循环。";
            case CHEN           -> "按时进食营养均衡的早餐，餐后可慢步5分钟促进消化，避免空腹剧烈运动。";
            case SI             -> "当前为思维高效时段，适合专注工作或学习，每60分钟起身活动3-5分钟。";
            case WU             -> "午间可闭目养神10-20分钟，即使无法入睡也有助于下午精力恢复。";
            case WEI            -> "适量补充温水，可进行低强度拉伸，避免午后立即投入高强度工作。";
            case SHEN           -> "当前记忆与运动能力最佳，可安排30分钟有氧运动或重点学习任务。";
            case YOU            -> "适合轻度拉伸或散步，避免高强度运动耗损肾气，准备晚餐轻食。";
            case XU             -> "建议进行冥想或腹式深呼吸5-10分钟，逐步降低交感神经兴奋性。";
            case HAI            -> "开始放松准备入睡：降低屏幕亮度，减少刺激性信息输入，23点前入睡最佳。";
        };
        // 若负荷偏高则追加提示
        if (score.getLoadScore() < 70) {
            base += " 当前身体负担偏重，今日避免额外的剧烈运动。";
        }
        return base;
    }

    private String buildSubHealthAdvice(MeridianTimeSlotEnum slot, ScoringResult score) {
        StringBuilder sb = new StringBuilder();
        if (score.getOxygenScore() < 70) {
            sb.append("深呼吸4-7-8法（吸气4秒、屏息7秒、呼气8秒）重复3组，改善氧合状态。");
        } else if (score.getRecoveryHealthScore() < 60) {
            sb.append("减少当前活动强度，找安静处静坐5分钟，专注于腹式呼吸。");
        } else if (score.getLoadScore() < 60) {
            sb.append("当前负荷偏重，建议暂停手头工作，闭目静休10分钟，补充温水。");
        } else {
            sb.append("适当放慢节奏，减少不必要的信息刺激，让自主神经得到短暂恢复。");
        }
        sb.append(" 若30分钟后指标无改善，建议休息。");
        return sb.toString();
    }

    private String buildAlertAdvice(MeridianTimeSlotEnum slot, ScoringResult score) {
        StringBuilder sb = new StringBuilder();
        sb.append("【失衡预警】建议立即：");
        List<String> criticals = score.getCriticalAbnormalities();
        if (criticals != null && !criticals.isEmpty()) {
            sb.append("① 停止一切剧烈活动，坐下或平躺休息；");
            sb.append("② 若伴有胸闷、气短、头晕等症状，请立即拨打急救电话或就近就医；");
            sb.append("③ 保持冷静，继续佩戴设备监测。");
        } else {
            sb.append("① 停止当前活动，找安静处静坐休息；");
            sb.append("② 进行腹式深呼吸5分钟；");
            sb.append("③ 补充温水，避免情绪激动；");
            sb.append("④ 若15分钟后状态无改善，建议就医排查。");
        }
        return sb.toString();
    }

    // ========== TCM描述辅助方法 ==========

    private String rhythmDesc(MeridianTimeSlotEnum slot, ScoringResult score) {
        return switch (slot) {
            case ZI, CHOU, YIN -> "夜间经络修复顺畅，心率与HRV处于正常睡眠范围";
            case MAO, CHEN     -> "清晨阳气升发平稳，心率节律与晨间活跃特性相符";
            case SI, WU        -> "上午气血运行充沛，脑力与体力储备良好";
            case WEI, SHEN     -> "午后气血疏导有序，精力调配平衡";
            case YOU, XU       -> "傍晚肾气收敛正常，自主神经逐步向副交感切换";
            case HAI           -> "亥时三焦通调，身体正在有序进入休眠准备";
        };
    }

    private String subHealthTcmDesc(MeridianTimeSlotEnum slot, ScoringResult score) {
        String dimension = score.getLoadScore() < score.getRecoveryHealthScore() ? "负荷偏重" : "恢复不足";
        return slot.getMeridian() + "经气机" + dimension + "，" + switch (slot) {
            case ZI, CHOU, YIN -> "夜间修复效率下降，可能影响白天气血充盈";
            case MAO, CHEN     -> "清晨阳气升发受阻，影响全天精力基础";
            case SI, WU        -> "脾心运化能力轻度减弱，气血循环效率降低";
            case WEI, SHEN     -> "小肠膀胱分清降浊功能承压";
            case YOU, XU       -> "肾气收藏与心包护心之力有所不足";
            case HAI            -> "三焦通调受阻，影响入睡质量";
        };
    }

    private String alertTcmDesc(MeridianTimeSlotEnum slot, ScoringResult score) {
        return switch (slot) {
            case ZI, CHOU, YIN -> "夜间经络修复中断，胆肝肺三经协同受损，气血运行紊乱";
            case MAO, CHEN     -> "清晨阳气升发受阻严重，胃肠运化与全身气机统御能力明显下降";
            case SI, WU        -> "脾心二经承受负荷超出阈值，运化与推动功能明显受损";
            case WEI, SHEN     -> "中下焦运化障碍，小肠膀胱泌别功能下降，代谢废物积聚";
            case YOU, XU       -> "肾精耗损严重，心包护心不足，阴阳转化衔接失调";
            case HAI           -> "三焦经气机严重受阻，百脉疏通障碍，影响全身协调";
        };
    }

    private String lightAdjustTip(MeridianTimeSlotEnum slot) {
        return switch (slot) {
            case ZI, CHOU, YIN -> "保持睡眠体位，避免翻身过频";
            case MAO            -> "温水洗漱后在室内缓慢活动，不宜受风寒";
            case CHEN           -> "规律进食温热早餐，细嚼慢咽";
            case SI             -> "每工作50分钟起身拉伸，保持专注但避免过度";
            case WU             -> "午间静卧闭目，深呼吸养心";
            case WEI            -> "温水少量多次补充，轻度拉伸腰背";
            case SHEN           -> "适度有氧活动30分钟以内，避免超量";
            case YOU            -> "轻度拉伸下肢，晚餐清淡为主";
            case XU             -> "冥想或轻音乐放松，避免情绪刺激";
            case HAI            -> "提前30分钟降低光线，准备入睡";
        };
    }

    private String urgentTip(MeridianTimeSlotEnum slot) {
        return "立即停止当前活动，安静休息，持续监测；如伴随不适症状请及时就医。";
    }

    // ========== 工具方法 ==========

    private String driversStr(List<String> drivers, int maxCount) {
        if (drivers == null || drivers.isEmpty()) return "";
        int end = Math.min(drivers.size(), maxCount);
        return String.join("、", drivers.subList(0, end));
    }

    private String fmt1(Double v) { return v == null ? "—" : String.format("%.1f", v); }
    private String fmt0(double v) { return String.format("%.0f", v); }
}
