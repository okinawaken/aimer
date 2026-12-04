package cn.nicomoe.aimer.study.scheduler;

import cn.nicomoe.aimer.study.service.token.StudyRoomTokenRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Token 记录同步调度器：每天为上游新增用户补充 Token 记录。 同步任务内部异步执行并加分布式锁，调度线程不被阻塞，多实例下也不会重复执行。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomTokenRecordSyncScheduler {

    private final StudyRoomTokenRecordService tokenRecordService;

    /**
     * 每天 0 点同步新增用户的 Token 记录。
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void sync() {
        tokenRecordService.syncNewUsers();
    }
}
