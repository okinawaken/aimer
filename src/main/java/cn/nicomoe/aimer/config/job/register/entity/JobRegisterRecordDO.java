package cn.nicomoe.aimer.config.job.register.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Comment;
import org.hibernate.annotations.DynamicInsert;
import xyz.erupt.jpa.model.MetaModel;

import java.io.Serial;

/**
 * 定时任务注册记录实体（表 {@code e_job_register_record}），记录已播种过的 {@link xyz.erupt.job.handler.EruptJobHandler}。
 * <p>存在记录即表示该任务已完成首次注册，后续启动不再重复播种，后台删除任务后重启也不会复活。</p>
 */
@Getter
@Setter
@ToString
@DynamicInsert
@Entity
@Table(name = "e_job_register_record", uniqueConstraints = @UniqueConstraint(name = "uk_handler_code", columnNames = "handler_code"))
@Comment(value = "定时任务注册记录表")
public class JobRegisterRecordDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务处理器编码，取处理器类的简单类名，对应 e_job.code
     */
    @Column(name = "handler_code", nullable = false, length = 128)
    @Comment(value = "任务处理器编码")
    private String handlerCode;
}
