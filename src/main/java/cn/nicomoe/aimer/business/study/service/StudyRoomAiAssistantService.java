package cn.nicomoe.aimer.business.study.service;

import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCardDTO;

/**
 * AI 套餐助手的身份与提示词。
 */
public interface StudyRoomAiAssistantService {

    /**
     * 生成切换执行身份的确认卡（不执行切换）。
     */
    StudyRoomAiAssistantIdentityCardDTO prepareIdentitySwitch(Long userId, Long tokenRecordId);

    /**
     * 本轮对话使用的系统提示词。
     */
    String prompt(Long userId);

    /**
     * 判断会话是否为「AI 套餐助手」页面创建的专属会话。
     */
    boolean isAssistantChat(Long chatId);
}
