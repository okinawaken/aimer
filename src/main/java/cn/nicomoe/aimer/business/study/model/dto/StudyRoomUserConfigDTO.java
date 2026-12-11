package cn.nicomoe.aimer.business.study.model.dto;

import cn.nicomoe.aimer.business.study.model.bo.StudyRoomUserConfigBO;
import lombok.Data;
import lombok.ToString;

/**
 * 用户配置的跨层载体（用户 ID + 配置内容 + 小程序 token）。
 */
@Data
public class StudyRoomUserConfigDTO {

    /**
     * 系统用户 ID
     */
    private Long userId;

    /**
     * 微信小程序 appid，见 {@link cn.nicomoe.aimer.business.study.enums.StudyRoomAppidEnum}
     */
    private String appid;

    /**
     * 微信小程序 token（JWT），属于凭据，禁止输出到日志
     */
    @ToString.Exclude
    private String token;

    /**
     * 自习室用户配置（放号时刻、自动签到开关）
     */
    private StudyRoomUserConfigBO config;
}
