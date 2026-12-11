package cn.nicomoe.aimer.business.study.model.entity;

import cn.nicomoe.aimer.business.study.model.bo.StudyRoomUserConfigBO;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Comment;
import org.hibernate.annotations.DynamicInsert;
import xyz.erupt.jpa.model.MetaModel;

import java.io.Serial;

/**
 * 自习室用户设置实体（表 {@code study_room_user_setting}），一个系统用户一份配置。
 */
@Getter
@Setter
@ToString
@DynamicInsert
@Entity
@Table(name = "study_room_user_setting",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_id", columnNames = "user_id"))
@Comment(value = "自习室用户设置表")
public class StudyRoomUserSettingDO extends MetaModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 系统用户 ID
     */
    @ColumnDefault(value = "0")
    @Column(name = "user_id", nullable = false)
    @Comment(value = "系统用户 ID")
    private Long userId;

    /**
     * 微信小程序 appid，见 {@link cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum}
     */
    @ColumnDefault(value = "''")
    @Column(name = "appid", nullable = false, length = 64)
    @Comment(value = "小程序 appid")
    private String appid;

    /**
     * 微信小程序 token（JWT），属于凭据，禁止输出到日志
     */
    @ColumnDefault(value = "''")
    @Column(name = "token", nullable = false, length = 1024)
    @Comment(value = "小程序 token")
    @ToString.Exclude
    private String token;

    /**
     * 配置 JSON，结构见 {@link StudyRoomUserConfigBO}（不含 token，token 见 {@link #token}），内含 Bark 地址等凭据，禁止输出到日志
     */
    @ToString.Exclude
    @ColumnDefault(value = "'{}'")
    @Column(name = "config_json", nullable = false, length = 4096)
    @Comment(value = "配置 JSON")
    private String configJson;
}
