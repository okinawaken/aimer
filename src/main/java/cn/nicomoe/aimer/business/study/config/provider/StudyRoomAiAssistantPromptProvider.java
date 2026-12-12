package cn.nicomoe.aimer.business.study.config.provider;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.service.StudyRoomAiAssistantService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import xyz.erupt.ai.constants.AiConst;
import xyz.erupt.core.context.MetaContext;
import xyz.erupt.core.prompt.SystemPromptProvider;
import xyz.erupt.upms.service.EruptUserService;

/**
 * 把 AI 套餐助手的提示词注入到专属会话的系统提示词中。
 * 通过服务端注入而不是 GET 查询参数，避免长提示词触发请求行长度限制；通用 AI Chat 会话不会命中。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAiAssistantPromptProvider implements SystemPromptProvider {

    private final EruptUserService eruptUserService;
    private final StudyRoomAiAssistantService aiAssistantService;

    @PostConstruct
    public void init() {
        SystemPromptProvider.registerProvider(this);
    }

    @Override
    public String getPrompt() {
        Long chatId = Convert.toLong(MetaContext.getVars().get(AiConst.VAR_CHAT_ID));
        if (aiAssistantService.isAssistantChat(chatId)) {
            Long currentUid = eruptUserService.getCurrentUid();
            return aiAssistantService.prompt(currentUid);
        }
        return StrUtil.EMPTY;
    }
}
