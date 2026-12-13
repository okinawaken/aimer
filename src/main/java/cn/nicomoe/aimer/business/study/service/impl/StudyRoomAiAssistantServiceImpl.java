package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantChatEnum;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import xyz.erupt.ai.model.AiChat;
import xyz.erupt.jpa.dao.EruptDao;
import xyz.erupt.tpl.engine.FreemarkerEngine;

import java.io.StringWriter;
import java.util.HashMap;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudyRoomAiAssistantServiceImpl implements StudyRoomAiAssistantService {

    private final EruptDao eruptDao;
    private final FreemarkerEngine promptTemplateEngine;

    @Override
    public String prompt(Long userId) {
        StringWriter writer = new StringWriter();
        promptTemplateEngine.render(promptTemplateEngine.getEngine(), "prompt/study-room-ai-assistant.ftl", new HashMap<>(), writer);
        return writer.toString();
    }

    @Override
    public boolean isAssistantChat(Long chatId) {
        if (Objects.nonNull(chatId)) {
            AiChat chat = eruptDao.find(AiChat.class, chatId);
            return Objects.nonNull(chat) && StrUtil.startWith(chat.getTitle(), StudyRoomAiAssistantChatEnum.ASSISTANT.getValue());
        }
        return false;
    }

}
