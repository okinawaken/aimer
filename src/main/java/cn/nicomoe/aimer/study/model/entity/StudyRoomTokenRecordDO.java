package cn.nicomoe.aimer.study.model.entity;

import cn.nicomoe.aimer.study.model.dto.StudyRoomTokenRecordInfoDTO;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Comment;
import xyz.erupt.annotation.Erupt;
import xyz.erupt.annotation.EruptField;
import xyz.erupt.annotation.sub_field.View;
import xyz.erupt.jpa.model.MetaModel;

import java.io.Serial;

/**
 * 自习室 Token 记录实体（表 {@code study_room_token_record}），记录自习室用户 ID 与其关联的小程序 Token。
 */
@Getter
@Setter
@ToString
@AutoMapper(target = StudyRoomTokenRecordInfoDTO.class)
@Erupt(name = "自习室Token记录")
@Entity
@Table(name = "study_room_token_record",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_id", columnNames = "user_id"),
        indexes = {
                @Index(name = "idx_user_name", columnList = "user_name"),
                @Index(name = "idx_mobile", columnList = "mobile")
        })
@Comment(value = "自习室 Token 记录表")
@AttributeOverrides(value = {
        @AttributeOverride(name = "createTime", column = @Column(name = "create_time", nullable = false)),
        @AttributeOverride(name = "updateTime", column = @Column(name = "update_time", nullable = false))
})
public class StudyRoomTokenRecordDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 自习室用户 ID（小程序用户 ID，即 JWT 中的 userid）
     */
    @EruptField(views = @View(title = "自习室用户 ID"))
    @Column(name = "user_id", nullable = false)
    @Comment(value = "自习室用户 ID")
    private Long userId;

    /**
     * 用户名
     */
    @EruptField(views = @View(title = "用户名"))
    @Column(name = "user_name", length = 64)
    @Comment(value = "用户名")
    private String userName;

    /**
     * 手机号
     */
    @EruptField(views = @View(title = "手机号"))
    @Column(name = "mobile", length = 20)
    @Comment(value = "手机号")
    private String mobile;

    /**
     * 小程序 Token（JWT），属于凭据，禁止输出到日志
     */
    @EruptField(views = @View(title = "小程序 Token", show = false))
    @ToString.Exclude
    @Column(name = "token", nullable = false, length = 1024)
    @Comment(value = "小程序 Token")
    private String token;
}
