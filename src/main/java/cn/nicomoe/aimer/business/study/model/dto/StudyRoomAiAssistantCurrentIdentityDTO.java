package cn.nicomoe.aimer.business.study.model.dto;

import lombok.Data;
import lombok.ToString;

/**
 * 当前账号绑定的小程序执行身份。
 */
@Data
public class StudyRoomAiAssistantCurrentIdentityDTO {

    /**
     * 小程序 Token（JWT），属于凭据，禁止输出到日志
     */
    @ToString.Exclude
    private String token;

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
