package cn.nicomoe.aimer.study.scheduler;

import cn.nicomoe.aimer.study.service.packagecatalog.StudyRoomPackageCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 套餐库同步调度器：每天 0 点从库中最大套餐 ID 开始向上探测，同步上游新增套餐。 同步任务在独立线程池中异步执行，不阻塞其他定时任务。
 */
@Component
@RequiredArgsConstructor
public class StudyRoomPackageCatalogSyncScheduler {

    private final StudyRoomPackageCatalogService packageCatalogService;

    /**
     * 每天 0 点同步新增套餐。
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void syncNewPackages() {
        packageCatalogService.syncNewPackages();
    }
}
