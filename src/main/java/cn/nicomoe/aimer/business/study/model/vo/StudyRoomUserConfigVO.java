package cn.nicomoe.aimer.business.study.model.vo;

import cn.nicomoe.aimer.business.study.model.bo.StudyRoomUserConfigBO;
import cn.nicomoe.aimer.business.study.model.dto.StudyRoomUserConfigDTO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.ToString;

/**
 * 用户配置的响应视图（用户 ID + 配置内容 + 小程序 token）。
 */
@Data
@AutoMapper(target = StudyRoomUserConfigDTO.class)
public class StudyRoomUserConfigVO {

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
