package cn.nicomoe.aimer.config.job;

import cn.nicomoe.aimer.config.job.register.EruptJobRegister;
import cn.nicomoe.aimer.config.job.register.repository.JobRegisterRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.erupt.jpa.dao.EruptDao;

/**
 * erupt-job 任务配置：注册启动时的任务播种器
 */
@Configuration
@RequiredArgsConstructor
public class EruptJobConfig {

    private final EruptDao eruptDao;
    private final ApplicationContext applicationContext;
    private final JobRegisterRecordRepository jobRegisterRecordRepository;

    @Bean
    public EruptJobRegister eruptJobRegistrar() {
        return new EruptJobRegister(eruptDao, applicationContext, jobRegisterRecordRepository);
    }
}
