package cn.nicomoe.aimer.business.study.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 自定义页面路由常量：同时是 {@code @TplAction} 值、菜单 value 与权限键。 取值必须小写、无前导斜杠、不带查询串。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class StudyRoomTplConstants {

    /**
     * 运营看板
     */
    public static final String DASHBOARD = "study/dashboard";

    /**
     * 自动预约任务管理
     */
    public static final String AUTO_RESERVE = "study/auto-reserve";

    /**
     * 签到签退
     */
    public static final String SIGN = "study/sign";

    /**
     * 套餐库（套餐中心）
     */
    public static final String PACKAGE_CATALOG = "study/package-catalog";

    /**
     * AI 套餐助手
     */
    public static final String AI_ASSISTANT = "study/ai-assistant";

    /**
     * 门店库（门店中心）
     */
    public static final String VENUE_CATALOG = "study/venue-catalog";

    /**
     * 下单向导
     */
    public static final String ORDER_WIZARD = "study/order-wizard";

    /**
     * 下单记录
     */
    public static final String ORDER_RECORD = "study/order-record";

    /**
     * 凭证管理
     */
    public static final String TOKEN_RECORD = "study/token-record";

    /**
     * 用户设置
     */
    public static final String USER_SETTING = "study/user-setting";
}
