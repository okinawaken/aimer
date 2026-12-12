package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;

/**
 * 当前账号绑定的小程序执行身份。
 */
@Data
public class StudyRoomAiAssistantCurrentIdentityDTO {

    /**
     * 是否已绑定小程序 Token
     */
    private Boolean hasToken;

    /**
     * 当前选择的小程序 appid
     */
    private String appid;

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
}
