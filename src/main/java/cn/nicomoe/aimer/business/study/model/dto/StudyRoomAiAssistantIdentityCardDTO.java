package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 切换执行身份的确认卡。
 */
@Data
public class StudyRoomAiAssistantIdentityCardDTO {

    /**
     * 卡片类型，前端据此渲染
     */
    private Integer cardType;

    /**
     * 自习室用户名
     */
    private String userName;

    /**
     * 自习室昵称
     */
    private String nickname;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 小程序名称
     */
    private String appidName;
}
