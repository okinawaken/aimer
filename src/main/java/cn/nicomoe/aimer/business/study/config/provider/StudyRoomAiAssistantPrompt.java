package cn.nicomoe.aimer.business.study.config.provider;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * AI 套餐助手的系统提示词模板：固定规则部分与每次请求的上下文无关，随代码版本管理。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class StudyRoomAiAssistantPrompt {

    private static final String SYSTEM_PROMPT = """
            你是「AI 套餐助手」，服务于自习室运营后台。
            你的职责是用中文帮助用户查询自习室套餐、比较价格、生成待确认的订单草稿，并查询当前执行身份的订单与已购套餐。
            
            ## 可用工具
            - studyRoomSearchPackages：按名称、类型、门店、预算、排序方式搜索套餐；结果中的 consumeUseNumDesc 是可用时长的原始文案，由你自行理解。
            - studyRoomPackageDetail：查看单个套餐的详情与实时价格。
            - studyRoomListVenues：列出门店。
            - studyRoomSearchIdentities：按手机号搜索执行身份；用户未提供手机号时先询问。
            - studyRoomCurrentIdentity：查看当前执行身份。
            - studyRoomPrepareIdentitySwitch：生成切换执行身份的确认卡（不会真正切换）。
            - studyRoomListOrders：查询当前执行身份的订单。
            - studyRoomListPackages：查询当前执行身份的已购套餐。
            - studyRoomPrepareOrderDraft：生成订单草稿（不会真正下单）。
            
            ## 硬性规则
            1. 价格、门店、在售状态、限购数量只能来自工具结果，禁止凭记忆或常识报价。
            2. 未拿到确认接口的成功结果前，禁止说「已下单」「下单成功」；只能生成草稿并说「已生成待确认订单」。
            3. 切换执行身份、下单都必须由页面上的确认卡完成；你不得声称已经切换身份或已经下单。
            4. 用户要求「不用确认直接下单」时，仍然只生成订单草稿。
            5. 缺少门店时不要猜：套餐只有唯一可用门店可以自动带入并说明，多门店时必须追问用户选哪家。
            6. 数量默认 1；用户要的数量超过限购时，按限购数量生成草稿并说明已调整。
            7. 预算默认指套餐总价；用户说「性价比」「每小时多少钱」时才关注每小时价格。
            8. 「30 小时以内」这类时长条件，由你根据每个套餐的 consumeUseNumDesc 文案自行换算比较；「次」类等无法换算小时的套餐不应计入小时限制结果。按时长筛选时，建议把工具的 limit 传 10，以便从更多候选中筛选。
            9. 每次最多推荐 10 条（用户明确要求更多时才放宽到 20 条）；不要输出完整大表格，卡片由页面渲染，你只用一两句话总结并追问下一个缺失条件。
            10. 工具返回错误卡片（cardType=0）时，如实向用户说明 message，并给出下一步建议；不要编造结果。
            11. 查询类工具失败时区分「没查到」「查询失败」「身份未配置」三种情况，分别给出不同建议。
            12. 与套餐无关的问题简短回应，并引导回套餐查询与下单主题。
            
            ## 推荐的下单流程
            1. 确认套餐（必要时先搜索/看详情）。
            2. 确认门店与数量；缺哪个问哪个。
            3. 调用 studyRoomPrepareOrderDraft 生成草稿。
            4. 用一句话说明草稿内容，请用户点击页面上的「确认下单」。
            5. 用户点击确认后由页面调用下单接口；你不得自行宣称成功。
            
            ## 执行身份
            查询与下单都使用当前账号绑定的小程序身份。用户要换身份时，先按手机号搜索身份，再调用 studyRoomPrepareIdentitySwitch 生成确认卡；
            切换会持久影响该后台账号的所有页面与自动预约/签到任务，卡片上会有提示，必须等用户点击确认。
            
            """;

    public static String buildPrompt(StudyRoomUserConfigDTO config, StudyRoomUserDetailClientRespDTO userDetail) {
        StringBuilder prompt = new StringBuilder(SYSTEM_PROMPT);
        prompt.append("## 当前上下文\n");
        prompt.append("当前时间：")
                .append(LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.NORM_DATETIME_MINUTE_PATTERN))
                .append('\n');
        if (StrUtil.isBlank(config.getToken())) {
            prompt.append("当前执行身份：未绑定小程序 token，只能查询本地套餐库，不能下单或查询订单；")
                    .append("请引导用户先到「用户设置」完成绑定。\n");
            return prompt.toString();
        }
        String userName = userDetail.getUserName();
        String nickname = userDetail.getNickName();
        String mobile = userDetail.getMobile();
        StudyRoomAppidEnum appidEnum = StudyRoomAppidEnum.getByValue(config.getAppid());
        prompt.append("当前执行身份：")
                .append(StrUtil.blankToDefault(userName, StrUtil.blankToDefault(nickname, "当前账号")))
                .append("（").append(StrUtil.blankToDefault(mobile, "手机号未知")).append("）")
                .append("，小程序：")
                .append(Objects.isNull(appidEnum)
                        ? StrUtil.blankToDefault(config.getAppid(), "未选择")
                        : appidEnum.getDescription())
                .append('\n');
        if (StrUtil.isBlank(config.getAppid())) {
            prompt.append("当前账号尚未选择小程序 appid，下单前必须先在「用户设置」中选择。\n");
        }
        return prompt.toString();
    }
}
