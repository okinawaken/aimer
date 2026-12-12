package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * AI 套餐助手订单草稿状态
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomAiAssistantDraftStatusEnum implements BaseEnum<Integer> {

    /**
     * 草稿有效，可确认下单
     */
    VALID(0, "可确认"),

    /**
     * 草稿已过期或执行身份已变化
     */
    EXPIRED(1, "已过期"),

    /**
     * 已确认并创建订单
     */
    CONFIRMED(2, "已下单");

    private final Integer value;

    private final String description;
}
