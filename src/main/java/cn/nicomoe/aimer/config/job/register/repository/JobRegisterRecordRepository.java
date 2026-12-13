package cn.nicomoe.aimer.config.job.register.repository;

import cn.nicomoe.aimer.config.job.register.entity.JobRegisterRecordDO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRegisterRecordRepository extends JpaRepository<JobRegisterRecordDO, Long> {

    /**
     * 按任务处理器编码判断是否已存在注册记录。
     */
    boolean existsByHandlerCode(String handlerCode);
}
