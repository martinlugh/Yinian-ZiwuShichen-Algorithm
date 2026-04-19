package com.yinian.ziwushichen.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;

/**
 * 生理指标计算工具类
 * 提供 HRV（心率变异性）相关指标的纯函数计算，不依赖 Spring 容器
 */
@Slf4j
public final class PhysioCalculatorUtil {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private PhysioCalculatorUtil() {}

    /**
     * 将 JSON 字符串形式的 RR 间期解析为 Double 列表
     * 格式示例：[820.0, 810.0, 835.0]
     *
     * @param rrJson JSON 数组字符串，为 null 或空时返回空列表
     * @return RR 间期列表（毫秒），解析失败时返回空列表
     */
    public static List<Double> parseRrIntervals(String rrJson) {
        if (rrJson == null || rrJson.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return MAPPER.readValue(rrJson, new TypeReference<List<Double>>() {});
        } catch (Exception e) {
            log.warn("RR间期JSON解析失败，原始值：{}，原因：{}", rrJson, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 计算 RMSSD（相邻 RR 间期差值的均方根，毫秒）
     * 反映副交感神经（迷走神经）活性，值越高表示自主神经调节越灵活
     *
     * @param rrIntervals RR 间期列表（毫秒），至少需要 2 个值
     * @return RMSSD 值（毫秒），数据不足时返回 -1.0
     */
    public static double calcRmssd(List<Double> rrIntervals) {
        if (rrIntervals == null || rrIntervals.size() < 2) {
            return -1.0;
        }
        double sumSqDiff = 0.0;
        int count = 0;
        for (int i = 1; i < rrIntervals.size(); i++) {
            double diff = rrIntervals.get(i) - rrIntervals.get(i - 1);
            sumSqDiff += diff * diff;
            count++;
        }
        return Math.sqrt(sumSqDiff / count);
    }

    /**
     * 计算 SDNN（全部 RR 间期的标准差，毫秒）
     * 反映整体自主神经活性，值越高表示心率变异性越好
     *
     * @param rrIntervals RR 间期列表（毫秒），至少需要 2 个值
     * @return SDNN 值（毫秒），数据不足时返回 -1.0
     */
    public static double calcSdnn(List<Double> rrIntervals) {
        if (rrIntervals == null || rrIntervals.size() < 2) {
            return -1.0;
        }
        double mean = calcMean(rrIntervals);
        double sumSqDiff = 0.0;
        for (double rr : rrIntervals) {
            double diff = rr - mean;
            sumSqDiff += diff * diff;
        }
        return Math.sqrt(sumSqDiff / rrIntervals.size());
    }

    /**
     * 计算列表均值
     *
     * @param values 数值列表（跳过 null）
     * @return 均值，列表为空时返回 0.0
     */
    public static double calcMean(List<Double> values) {
        if (values == null || values.isEmpty()) return 0.0;
        double sum = 0.0;
        int count = 0;
        for (Double v : values) {
            if (v != null) { sum += v; count++; }
        }
        return count > 0 ? sum / count : 0.0;
    }

    /**
     * 计算列表标准差
     *
     * @param values 数值列表
     * @param mean   已计算的均值
     * @return 标准差，数据不足时返回 0.0
     */
    public static double calcStd(List<Double> values, double mean) {
        if (values == null || values.size() < 2) return 0.0;
        double sumSq = 0.0;
        int count = 0;
        for (Double v : values) {
            if (v != null) { sumSq += (v - mean) * (v - mean); count++; }
        }
        return count > 1 ? Math.sqrt(sumSq / count) : 0.0;
    }

    /**
     * 将两组 RR 间期列表合并后计算 RMSSD
     * 用于跨多条原始记录合并计算窗口级 HRV
     *
     * @param allRrLists 多条原始记录的 RR 间期列表集合
     * @return 合并后的 RMSSD，或 -1.0（数据不足）
     */
    public static double calcCombinedRmssd(List<List<Double>> allRrLists) {
        if (allRrLists == null || allRrLists.isEmpty()) return -1.0;
        java.util.List<Double> combined = new java.util.ArrayList<>();
        for (List<Double> list : allRrLists) {
            if (list != null) combined.addAll(list);
        }
        return calcRmssd(combined);
    }

    /** 安全取 double 值，null 时返回默认值 */
    public static double safe(Double val, double def) {
        return val != null ? val : def;
    }

    /** 将值约束在 [min, max] 范围内 */
    public static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}
