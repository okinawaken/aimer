package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.config.provider.StudyRoomAiAssistantPrompt;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantCardTypeEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAiAssistantChatEnum;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAiAssistantIdentityCardDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomTokenRecordInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserDetailClientRespDTO;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantService;
import cn.nicomoe.aimer.business.study.service.StudyRoomTokenRecordService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import cn.nicomoe.aimer.util.CheckUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import xyz.erupt.ai.model.AiChat;
import xyz.erupt.jpa.dao.EruptDao;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudyRoomAiAssistantServiceImpl implements StudyRoomAiAssistantService {

    private final EruptDao eruptDao;
    private final StudyRoomUserService userService;
    private final StudyRoomUserSettingService settingService;
    private final StudyRoomTokenRecordService tokenRecordService;

    @Override
    public StudyRoomAiAssistantIdentityCardDTO prepareIdentitySwitch(Long userId, Long tokenRecordId) {
        StudyRoomUserConfigDTO configDTO = settingService.get(userId);
        StudyRoomTokenRecordInfoDTO recordInfoDTO = tokenRecordService.get(tokenRecordId);

        CheckUtils.throwIfEmpty(configDTO.getToken(), "当前账号尚未绑定小程序 token，请先在「用户设置」中完成绑定");
        CheckUtils.throwIfNull(configDTO.getAppid(), "当前账号未选择有效的小程序 appid，请先在「用户设置」中选择");

        StudyRoomAiAssistantIdentityCardDTO cardDTO = new StudyRoomAiAssistantIdentityCardDTO();
        cardDTO.setCardType(StudyRoomAiAssistantCardTypeEnum.IDENTITY_SWITCH.getValue());
        cardDTO.setUserName(recordInfoDTO.getUserName());
        cardDTO.setNickname(recordInfoDTO.getNickname());
        cardDTO.setMobile(recordInfoDTO.getMobile());
        cardDTO.setAppidName(StudyRoomAppidEnum.getByValue(configDTO.getAppid()).getDescription());
        return cardDTO;
    }

    @Override
    public String prompt(Long userId) {
        StudyRoomUserConfigDTO config = settingService.get(userId);
        StudyRoomUserDetailClientRespDTO userDetail = userService.userDetail();
        return StudyRoomAiAssistantPrompt.buildPrompt(config, userDetail);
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
