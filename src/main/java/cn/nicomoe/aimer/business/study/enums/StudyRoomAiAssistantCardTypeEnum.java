package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * AI 套餐助手工具结果的卡片类型，前端据此选择渲染方式。
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomAiAssistantCardTypeEnum implements BaseEnum<Integer> {

    /**
     * 工具执行失败
     */
    ERROR(0, "错误"),

    /**
     * 套餐列表
     */
    PACKAGE_LIST(1, "套餐列表"),

    /**
     * 套餐详情
     */
    PACKAGE_DETAIL(2, "套餐详情"),

    /**
     * 门店列表
     */
    VENUE_LIST(3, "门店列表"),

    /**
     * 身份候选列表
     */
    IDENTITY_CANDIDATES(4, "身份候选列表"),

    /**
     * 切换执行身份确认卡
     */
    IDENTITY_SWITCH(5, "切换执行身份确认卡"),

    /**
     * 订单草稿
     */
    ORDER_DRAFT(6, "订单草稿"),

    /**
     * 订单列表
     */
    ORDER_LIST(7, "订单列表"),

    /**
     * 已购套餐列表
     */
    USER_PACKAGE_LIST(8, "已购套餐列表");

    private final Integer value;

    private final String description;
}
