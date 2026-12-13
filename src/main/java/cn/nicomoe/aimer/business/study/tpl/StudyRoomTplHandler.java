package cn.nicomoe.aimer.business.study.tpl;

import cn.nicomoe.aimer.business.study.constant.StudyRoomTplConstants;
import org.springframework.stereotype.Component;
import xyz.erupt.annotation.sub_erupt.Tpl;
import xyz.erupt.tpl.annotation.EruptTpl;
import xyz.erupt.tpl.annotation.TplAction;

import java.util.HashMap;
import java.util.Map;

/**
 * 自习室自定义页面处理器（Native 引擎）。 引擎只输出静态 HTML 并替换 {@code ${base}}，页面数据由前端 fetch {@code /erupt-api/business/study/**} 获取； 方法上的 {@code @TplAction} 只为登记路由与权限键，返回值不被消费。
 */
@Component
@EruptTpl(engine = Tpl.Engine.Native)
public class StudyRoomTplHandler {

    /**
     * 运营看板。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.DASHBOARD, path = "/public/business/study/dashboard/html/dashboard.html")
    public Map<String, Object> dashboard() {
        return new HashMap<>();
    }

    /**
     * 自动预约任务管理。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.AUTO_RESERVE, path = "/public/business/study/auto-reserve/html/auto-reserve.html")
    public Map<String, Object> autoReserve() {
        return new HashMap<>();
    }

    /**
     * 签到签退。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.SIGN, path = "/public/business/study/sign/html/sign.html")
    public Map<String, Object> sign() {
        return new HashMap<>();
    }

    /**
     * 套餐库（套餐中心）。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.PACKAGE_CATALOG, path = "/public/business/study/package-catalog/html/package-catalog.html")
    public Map<String, Object> packageCatalog() {
        return new HashMap<>();
    }

    /**
     * AI 套餐助手。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.AI_ASSISTANT, path = "/public/business/study/ai-assistant/html/ai-assistant.html")
    public Map<String, Object> aiAssistant() {
        return new HashMap<>();
    }

    /**
     * 门店库（门店中心）。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.VENUE_CATALOG, path = "/public/business/study/venue-catalog/html/venue-catalog.html")
    public Map<String, Object> venueCatalog() {
        return new HashMap<>();
    }

    /**
     * 下单向导。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.ORDER_WIZARD, path = "/public/business/study/order-wizard/html/order-wizard.html")
    public Map<String, Object> orderWizard() {
        return new HashMap<>();
    }

    /**
     * 下单记录。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.ORDER_RECORD, path = "/public/business/study/order-record/html/order-record.html")
    public Map<String, Object> orderRecord() {
        return new HashMap<>();
    }

    /**
     * 凭证管理。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.TOKEN_RECORD, path = "/public/business/study/token-record/html/token-record.html")
    public Map<String, Object> tokenRecord() {
        return new HashMap<>();
    }

    /**
     * 用户设置。 返回：空模型（Native 不使用）
     */
    @TplAction(value = StudyRoomTplConstants.USER_SETTING, path = "/public/business/study/user-setting/html/user-setting.html")
    public Map<String, Object> userSetting() {
        return new HashMap<>();
    }
}
