package cn.nicomoe.aimer.business.study.scheduler;

import cn.hutool.core.util.StrUtil;
import cn.nicomoe.aimer.business.study.enums.StudyRoomAutoReserveTriggerTypeEnum;
import cn.nicomoe.aimer.business.study.model.bo.StudyRoomUserConfigBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomAutoReserveTaskInfoDTO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import cn.nicomoe.aimer.business.study.model.event.StudyRoomAutoReserveExecuteEvent;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveTaskService;
import cn.nicomoe.aimer.business.study.service.StudyRoomUserSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import xyz.erupt.job.handler.EruptJobHandler;

import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * 自动预约任务：每分钟扫描用户配置，放号时刻已过时列举该用户启用中的任务并发布执行事件。 执行异步进行，扫描不等结果。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomAutoReserveScheduler implements EruptJobHandler {

    private final StudyRoomAutoReserveTaskService taskService;
    private final StudyRoomUserSettingService settingService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public String name() {
        return "自动预约扫描";
    }

    @Override
    public String cron() {
        return "0 * * * * ?";
    }

    @Override
    public String exec(String code, String param) {
        List<StudyRoomUserConfigDTO> userConfigDTOList = settingService.listAllConfigs();
        LocalTime nowTime = LocalTime.now();
        for (StudyRoomUserConfigDTO userConfigDTO : userConfigDTOList) {
            StudyRoomUserConfigBO userConfigBO = userConfigDTO.getConfig();
            if (Objects.nonNull(userConfigBO) && this.isInReleaseWindow(nowTime, userConfigBO.getReleaseTime())) {
                List<StudyRoomAutoReserveTaskInfoDTO> taskInfoDTOList = taskService.listEnabledTasks(userConfigDTO.getUserId());
                for (StudyRoomAutoReserveTaskInfoDTO taskInfoDTO : taskInfoDTOList) {
                    StudyRoomAutoReserveExecuteEvent event = new StudyRoomAutoReserveExecuteEvent(taskInfoDTO.getId(), StudyRoomAutoReserveTriggerTypeEnum.SCHEDULED.getValue());
                    eventPublisher.publishEvent(event);
                }
            }
        }
        return StrUtil.EMPTY;
    }

    /**
     * 判断当前时刻是否落在放号窗口 {@code [releaseTime, releaseTime + 1min)} 内。
     * <p>窗口右端开区间，避免 cron 在 {@code releaseTime + 1min} 整点再次命中；
     * 放号时刻在 23:59 之后时窗口跨天，需要单独处理回绕。</p>
     */
    private boolean isInReleaseWindow(LocalTime nowTime, LocalTime releaseTime) {
        if (Objects.isNull(releaseTime)) {
            return false;
        }
        LocalTime windowEnd = releaseTime.plusMinutes(1);
        if (!windowEnd.isAfter(releaseTime)) {
            return !nowTime.isBefore(releaseTime) || nowTime.isBefore(windowEnd);
        }
        return !nowTime.isBefore(releaseTime) && nowTime.isBefore(windowEnd);
    }
}
