package cn.nicomoe.aimer.business.study.enums;

import cn.nicomoe.aimer.enums.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * AI 套餐助手会话：专属页创建的会话标题前缀。
 * 只有这类会话允许生成订单草稿，避免通用 AI Chat 页误用下单工具。
 */
@Getter
@RequiredArgsConstructor
public enum StudyRoomAiAssistantChatEnum implements BaseEnum<String> {

    /**
     * AI 套餐助手专属会话
     */
    ASSISTANT("AI 套餐助手", "AI 套餐助手会话");

    private final String value;

    private final String description;
}
