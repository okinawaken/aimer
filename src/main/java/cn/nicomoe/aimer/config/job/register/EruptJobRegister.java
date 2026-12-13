package cn.nicomoe.aimer.config.job.register;

import cn.nicomoe.aimer.config.job.register.entity.JobRegisterRecordDO;
import cn.nicomoe.aimer.config.job.register.repository.JobRegisterRecordRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.util.ClassUtils;
import xyz.erupt.job.handler.EruptJobHandler;
import xyz.erupt.job.model.EruptJob;
import xyz.erupt.jpa.dao.EruptDao;

import java.util.Map;

/**
 * 启动时把容器中的 {@link EruptJobHandler} 首次播种到 e_job 表，每个处理器只注册一次。
 */
@RequiredArgsConstructor
public class EruptJobRegister implements ApplicationRunner {

    private final EruptDao eruptDao;
    private final ApplicationContext applicationContext;
    private final JobRegisterRecordRepository jobRegisterRecordRepository;

    @Override
    public void run(ApplicationArguments args) {
        Map<String, EruptJobHandler> beansOfType = applicationContext.getBeansOfType(EruptJobHandler.class);
        for (EruptJobHandler eruptJobHandler : beansOfType.values()) {
            EruptJobRegister register = applicationContext.getBean(EruptJobRegister.class);
            register.addJob(eruptJobHandler);
        }
    }

    @Transactional(rollbackOn = Exception.class)
    public void addJob(EruptJobHandler eruptJobHandler) {
        Class<?> handlerClass = ClassUtils.getUserClass(eruptJobHandler);
        String code = handlerClass.getSimpleName();

        boolean exist = jobRegisterRecordRepository.existsByHandlerCode(code);
        if (!exist) {
            EruptJob eruptJob = new EruptJob();
            eruptJob.setCode(code);
            eruptJob.setHandler(handlerClass.getName());
            eruptJob.setName(eruptJobHandler.name());
            eruptJob.setCron(eruptJobHandler.cron());
            eruptJob.setHandlerParam(eruptJobHandler.param());
            eruptJob.setStatus(true);
            eruptJob.setRecordLog(false);
            eruptDao.persistIfNotExist(EruptJob.class, eruptJob, "code", code);

            JobRegisterRecordDO jobRegisterRecordDO = new JobRegisterRecordDO();
            jobRegisterRecordDO.setHandlerCode(code);
            jobRegisterRecordRepository.saveAndFlush(jobRegisterRecordDO);
        }
    }
}
