package com.yinian.ziwushichen.common.constants;

/**
 * 系统通用常量
 * 包含接口版本、分页默认值、逻辑删除标记等通用系统参数
 */
public final class SystemConstants {

    private SystemConstants() {}

    // ===== 接口版本 =====
    /** 当前API版本号 */
    public static final String API_VERSION = "v1";

    // ===== 逻辑删除 =====
    /** 逻辑删除：未删除 */
    public static final int NOT_DELETED = 0;
    /** 逻辑删除：已删除 */
    public static final int DELETED = 1;

    // ===== 分页默认值 =====
    /** 默认页码 */
    public static final int DEFAULT_PAGE_NUM  = 1;
    /** 默认每页条数 */
    public static final int DEFAULT_PAGE_SIZE = 20;
    /** 最大每页条数限制 */
    public static final int MAX_PAGE_SIZE     = 200;

    // ===== 状态标记 =====
    /** 通用状态：启用 */
    public static final int STATUS_ENABLED  = 1;
    /** 通用状态：禁用 */
    public static final int STATUS_DISABLED = 0;

    // ===== 时区 =====
    /** 系统时区 */
    public static final String TIMEZONE = "Asia/Shanghai";

    // ===== 评估数据来源标记 =====
    /** 数据来源：可穿戴设备 */
    public static final String DATA_SOURCE_WEARABLE = "WEARABLE";
    /** 数据来源：手动录入 */
    public static final String DATA_SOURCE_MANUAL   = "MANUAL";
}
