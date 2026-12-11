package cn.nicomoe.aimer.business.study.listener;

import cn.nicomoe.aimer.business.study.model.event.StudyRoomAutoReserveExecuteEvent;
import cn.nicomoe.aimer.business.study.service.StudyRoomAutoReserveExecutorService;
import cn.nicomoe.aimer.util.GsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 自动预约执行事件监听器：异步转交执行器。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomAutoReserveExecuteListener {

    private final StudyRoomAutoReserveExecutorService executorService;

    /**
     * 处理自动预约执行事件。
     */
    @Async(value = "taskExecutor")
    @EventListener
    public void onExecuteEvent(StudyRoomAutoReserveExecuteEvent event) {
        log.info("收到自动预约执行事件：event={}", GsonUtils.toJson(event));
        executorService.execute(event.getTaskId(), event.getTriggerType());
    }
}
