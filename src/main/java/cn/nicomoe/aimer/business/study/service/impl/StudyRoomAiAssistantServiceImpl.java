package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantChatEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantService;
import cn.nicomoe.aimer.business.study.service.StudyRoomTokenRecordService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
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
    private final StudyRoomUserSettingService settingService;
    private final StudyRoomTokenRecordService tokenRecordService;

    @Override
    public StudyRoomAiAssistantIdentityCardDTO prepareIdentitySwitch(Long userId, Long tokenRecordId) {
        StudyRoomUserConfigDTO configDTO = settingService.get(userId);
        StudyRoomTokenRecordInfoDTO recordInfoDTO = tokenRecordService.get(tokenRecordId);

        StudyRoomAiAssistantIdentityCardDTO cardDTO = new StudyRoomAiAssistantIdentityCardDTO();
        cardDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.IDENTITY_SWITCH.getValue());
        cardDTO.setUserName(recordInfoDTO.getUserName());
        cardDTO.setNickname(recordInfoDTO.getNickname());
        cardDTO.setMobile(recordInfoDTO.getMobile());
        cardDTO.setAppidName(StudyRoomAppidEnum.getByValueOrDefault(configDTO.getAppid(), StudyRoomAppidEnum.SHI_BU_WO_DAI).getDescription());
        return cardDTO;
    }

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
