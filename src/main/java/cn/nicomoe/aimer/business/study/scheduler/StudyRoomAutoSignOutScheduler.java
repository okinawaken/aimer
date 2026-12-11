package cn.nicomoe.aimer.business.study.scheduler;

import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoSignOutEnableEnum;
import cn.nicomoe.aimer.business.study.model.bo.StudyRoomUserConfigBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.event.StudyRoomAutoSignOutExecuteEvent;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 自动签退调度器：扫描开启自动签退的用户并发布执行事件，到期判断在过滤器里。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoSignOutScheduler {

    private final StudyRoomUserSettingService settingService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 扫描已开启自动签退的用户并发布执行事件。
     */
    @Scheduled(cron = "0 0/10 * * * ?")
    public void scan() {
        List<StudyRoomUserConfigDTO> userConfigDTOList = settingService.listAllConfigs();
        for (StudyRoomUserConfigDTO userConfigDTO : userConfigDTOList) {
            StudyRoomUserConfigBO configBO = userConfigDTO.getConfig();
            if (Objects.nonNull(configBO) && StudyRoomAutoSignOutEnableEnum.isEnabled(configBO.getSignOutEnable())) {
                StudyRoomAutoSignOutExecuteEvent event = new StudyRoomAutoSignOutExecuteEvent(userConfigDTO.getUserId());
                eventPublisher.publishEvent(event);
            }
        }
    }
}
