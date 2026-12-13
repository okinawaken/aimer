package cn.nicomoe.aimer.business.study.service;

/**
 * AI 套餐助手的会话识别与提示词。
 */
public interface StudyRoomAiAssistantService {

    /**
     * 本轮对话使用的系统提示词。
     */
    String prompt(Long userId);

    /**
     * 判断会话是否为「AI 套餐助手」页面创建的专属会话。
     */
    boolean isAssistantChat(Long chatId);
}
